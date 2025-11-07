package com.webhook_wrapper.facebook;

import com.webhook_wrapper.config.AppProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.*;

@Component
public class FacebookClient {
    private final RestTemplate restTemplate;
    private final AppProperties appProperties;

    public FacebookClient(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.restTemplate = createConfiguredRestTemplate();
        
        System.setProperty("REDACTED", "true");
        System.setProperty("REDACTED", "dns,sun");
        
        System.out.println("FacebookClient initialized with configured RestTemplate");
    }
    
    private RestTemplate createConfiguredRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        
        factory.setConnectTimeout(15000); // 15 seconds connection timeout
        factory.setReadTimeout(30000);    // 30 seconds read timeout
        
        RestTemplate template = new RestTemplate(factory);
        
        System.out.println("RestTemplate configured - Connect timeout: 15s, Read timeout: 30s");
        return template;
    }

    public Map<String, Object> fetchPostsAndComments() {
        return fetchPostsAndComments(null, 100);
    }
    
    public Map<String, Object> fetchPostsAndComments(Long sinceTimestamp, int limit) {
        AppProperties.Page firstPage = appProperties.getFb().getPages().get(0);
        return fetchPostsAndComments(firstPage.getPageId(), firstPage.getAccessToken(), sinceTimestamp, limit);
    }
    
    public Map<String, Object> fetchPostsAndComments(String pageId, String accessToken, Long sinceTimestamp, int limit) {
        System.out.println("Fetching all posts with comments from Facebook API for page: " + pageId);

        Map<String, Object> postsResponse = fetchAllPosts(pageId, accessToken);
        
        if (postsResponse == null || postsResponse.get("data") == null) {
            System.out.println("No posts found in Facebook API response");
            return java.util.Collections.emptyMap();
        }

        Object dataObj = postsResponse.get("data");
        if (dataObj instanceof List<?>) {
            List<?> posts = (List<?>) dataObj;
            System.out.println("Fetched " + posts.size() + " posts from Facebook API");
            
            long since = (sinceTimestamp != null && sinceTimestamp > 0) ? sinceTimestamp : 0;
            
            for (Object postObj : posts) {
                if (!(postObj instanceof Map)) continue;
                @SuppressWarnings("unchecked")
                Map<String, Object> post = (Map<String, Object>) postObj;
                String postId = (String) post.get("id");
                if (postId == null) continue;

                List<Map<String, Object>> comments = fetchCommentsForPost(postId, accessToken, since, limit);
                
                Map<String, Object> commentsWrapper = new HashMap<>();
                commentsWrapper.put("data", comments);
                post.put("comments", commentsWrapper);
            }
        }

        return postsResponse;
    }
    
    /**
     * Step 1: Fetch all posts from the Facebook page (without comments)
     */
    private Map<String, Object> fetchAllPosts() {
        AppProperties.Page firstPage = appProperties.getFb().getPages().get(0);
        return fetchAllPosts(firstPage.getPageId(), firstPage.getAccessToken());
    }
    
    private Map<String, Object> fetchAllPosts(String pageId, String accessToken) {
        String urlString = "https://graph.facebook.com/" + appProperties.getFb().getApiVersion() + "/" + 
                          pageId + "/posts" +
                          "?fields=id,message,created_time,permalink_url" +
                          "&access_token=" + accessToken;

        try {
            URI postsUri = URI.create(urlString);
            ResponseEntity<Map> postsResp = restTemplate.exchange(
                postsUri,
                HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()),
                Map.class
            );
            return postsResp.getBody();
        } catch (Exception e) {
            System.err.println("Error fetching posts: " + e.getMessage());
            throw e;
        }
    }
    
    /**
     * Step 2: Fetch comments for a specific post (this method will be called n times)
     */
    private List<Map<String, Object>> fetchCommentsForPost(String postId, String accessToken, long sinceTimestamp, int limit) {
        String urlString = "https://graph.facebook.com/" + appProperties.getFb().getApiVersion() + "/" + 
                          postId + "/comments" +
                          "?fields=id,message,from,created_time";
        
        if (sinceTimestamp > 0) {
            urlString += "&since=" + sinceTimestamp;
        }
        
        urlString += "&limit=" + limit + "&access_token=" + accessToken;

        try {
            URI commentsUri = URI.create(urlString);
            ResponseEntity<Map> commentsResp = restTemplate.exchange(
                commentsUri,
                HttpMethod.GET,
                new HttpEntity<>(new HttpHeaders()),
                Map.class
            );
            
            Map<String, Object> body = commentsResp.getBody();
            if (body == null) return new ArrayList<>();
            
            Object data = body.get("data");
            if (data instanceof List<?>) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> commentsList = (List<Map<String, Object>>) data;
                System.out.println("Fetched " + commentsList.size() + " comments for post " + postId);
                return commentsList;
            }
        } catch (Exception e) {
            System.err.println("Error fetching comments for post " + postId + ": " + e.getMessage());
        }
        
        return new ArrayList<>();
    }
}
