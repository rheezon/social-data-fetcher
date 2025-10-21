package com.webhook_wrapper.facebook;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * File-based timestamp tracker to store the last successful fetch time.
 * Uses a local JSON file instead of Redis to avoid external dependencies and costs.
 */
@Component
public class FileTimestampTracker {
    private static final String TIMESTAMP_FILE = "fb_comments_timestamp.json";
    private static final String TIMESTAMP_KEY = "lastFetchTimestamp";
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Object fileLock = new Object(); // Synchronization for file operations
    
    public FileTimestampTracker() {
        System.out.println("FileTimestampTracker initialized with file: " + TIMESTAMP_FILE);
        createFileIfNotExists();
    }
    
    /**
     * Get the last fetch timestamp as Unix epoch seconds.
     * If no timestamp exists, returns 0 to fetch all historical data.
     * 
     * @return Unix timestamp of last successful fetch, or 0 if none exists
     */
    public long getLastFetchTimestamp() {
        synchronized (fileLock) {
            try {
                File file = new File(TIMESTAMP_FILE);
                if (!file.exists()) {
                    System.out.println("Timestamp file doesn't exist, returning 0 (first run)");
                    return 0;
                }
                
                Map<String, Object> data = objectMapper.readValue(file, Map.class);
                Object timestampObj = data.get(TIMESTAMP_KEY);
                
                if (timestampObj != null) {
                    long timestamp;
                    if (timestampObj instanceof Number) {
                        timestamp = ((Number) timestampObj).longValue();
                    } else {
                        timestamp = Long.parseLong(timestampObj.toString());
                    }
                    System.out.println("✓ Successfully read timestamp from file: " + timestamp + " (" + Instant.ofEpochSecond(timestamp) + ")");
                    return timestamp;
                }
                
            } catch (IOException e) {
                System.err.println("Error reading timestamp file: " + e.getMessage());
            } catch (NumberFormatException e) {
                System.err.println("Error parsing timestamp from file - invalid number format: " + e.getMessage());
            } catch (Exception e) {
                System.err.println("Unexpected error reading timestamp file: " + e.getMessage());
            }
            
            System.out.println("No valid timestamp found in file, returning 0 (will fetch all data)");
            return 0;
        }
    }
    
    /**
     * Update the last fetch timestamp to the current time.
     */
    public void updateLastFetchTimestamp() {
        updateLastFetchTimestamp(Instant.now().getEpochSecond());
    }
    
    /**
     * Update the last fetch timestamp to a specific time.
     * 
     * @param epochSeconds Unix timestamp in seconds
     */
    public void updateLastFetchTimestamp(long epochSeconds) {
        synchronized (fileLock) {
            try {
                System.out.println("Attempting to update file timestamp to: " + epochSeconds + " (" + Instant.ofEpochSecond(epochSeconds) + ")");
                
                Map<String, Object> data = new HashMap<>();
                data.put(TIMESTAMP_KEY, epochSeconds);
                data.put("lastUpdated", Instant.now().toString());
                data.put("description", "Last successful Facebook comments fetch timestamp");
                
                File file = new File(TIMESTAMP_FILE);
                objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, data);
                
                System.out.println("✓ Successfully updated file timestamp: " + epochSeconds);
                
                long verifiedTimestamp = getLastFetchTimestamp();
                if (verifiedTimestamp != epochSeconds) {
                    System.err.println("⚠️ Timestamp verification failed! Expected: " + epochSeconds + ", Got: " + verifiedTimestamp);
                }
                
            } catch (IOException e) {
                System.err.println("Error writing timestamp to file: " + e.getMessage());
                e.printStackTrace();
            } catch (Exception e) {
                System.err.println("Unexpected error updating timestamp file: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    /**
     * Reset the timestamp tracker (useful for testing or full resync).
     */
    public void reset() {
        synchronized (fileLock) {
            try {
                File file = new File(TIMESTAMP_FILE);
                if (file.exists()) {
                    boolean deleted = file.delete();
                    if (deleted) {
                        System.out.println("File timestamp tracker reset - next sync will fetch all data");
                    } else {
                        System.err.println("Failed to delete timestamp file");
                    }
                } else {
                    System.out.println("Timestamp file doesn't exist, nothing to reset");
                }
            } catch (Exception e) {
                System.err.println("Error resetting file timestamp tracker: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    /**
     * Check if the file system is accessible for read/write operations.
     * 
     * @return true if file operations work, false otherwise
     */
    public boolean isFileSystemHealthy() {
        synchronized (fileLock) {
            try {
                // Try to create/write a test file
                File testFile = new File("test_write_" + System.currentTimeMillis() + ".tmp");
                testFile.createNewFile();
                testFile.delete();
                return true;
            } catch (Exception e) {
                System.err.println("File system health check failed: " + e.getMessage());
                return false;
            }
        }
    }
    
    /**
     * Get information about the current state for monitoring/debugging.
     * 
     * @return Status information
     */
    public String getStatus() {
        try {
            long timestamp = getLastFetchTimestamp();
            boolean fileHealthy = isFileSystemHealthy();
            File file = new File(TIMESTAMP_FILE);
            
            return String.format("File Timestamp Tracker Status:\n" +
                "  - File System Healthy: %s\n" +
                "  - Timestamp File Exists: %s\n" +
                "  - File Path: %s\n" +
                "  - Last Timestamp: %d (%s)\n",
                fileHealthy,
                file.exists(),
                file.getAbsolutePath(),
                timestamp, 
                timestamp > 0 ? Instant.ofEpochSecond(timestamp).toString() : "None");
        } catch (Exception e) {
            return "Error getting status: " + e.getMessage();
        }
    }
    
    /**
     * Create the timestamp file if it doesn't exist
     */
    private void createFileIfNotExists() {
        synchronized (fileLock) {
            try {
                File file = new File(TIMESTAMP_FILE);
                if (!file.exists()) {
                    Map<String, Object> initialData = new HashMap<>();
                    initialData.put(TIMESTAMP_KEY, 0);
                    initialData.put("created", Instant.now().toString());
                    initialData.put("description", "Facebook comments fetch timestamp tracker");
                    
                    objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, initialData);
                    System.out.println("Created initial timestamp file: " + file.getAbsolutePath());
                }
            } catch (IOException e) {
                System.err.println("Error creating initial timestamp file: " + e.getMessage());
            }
        }
    }
}
