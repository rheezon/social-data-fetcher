package com.webhook_wrapper.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix="app")
public class AppProperties {
    private Fb fb = new Fb();

    public static class Fb {
        private String apiVersion;
        private int fetchIntervalSeconds;
        private java.util.List<Page> pages = new java.util.ArrayList<>();

        // getters and setters
        public String getApiVersion() {
            return apiVersion;
        }
        public void setApiVersion(String apiVersion) {
            this.apiVersion = apiVersion;
        }
        public int getFetchIntervalSeconds() {
            return fetchIntervalSeconds;
        }
        public void setFetchIntervalSeconds(int fetchIntervalSeconds) {
            this.fetchIntervalSeconds = fetchIntervalSeconds;
        }
        public java.util.List<Page> getPages() {
            return pages;
        }
        public void setPages(java.util.List<Page> pages) {
            this.pages = pages;
        }
    }

    public static class Page {
        private String pageId;
        private String accessToken;
        private String sheetRange;
        private int limit = 100;

        public String getPageId() {
            return pageId;
        }
        public void setPageId(String pageId) {
            this.pageId = pageId;
        }
        public String getAccessToken() {
            return accessToken;
        }
        public void setAccessToken(String accessToken) {
            this.accessToken = accessToken;
        }
        public String getSheetRange() {
            return sheetRange;
        }
        public void setSheetRange(String sheetRange) {
            this.sheetRange = sheetRange;
        }
        public int getLimit() {
            return limit;
        }
        public void setLimit(int limit) {
            this.limit = limit;
        }
    }

    public Fb getFb() {
        return fb;
    }
}
