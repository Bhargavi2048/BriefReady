package com.neuralnexus.briefready.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "briefready.llm")
public class LlmProperties {

    private String provider = "gemini";
    private String apiKey = "";
    private String model = "gemini-3.5-flash-lite";
    private String baseUrl = "";
    private int timeoutSeconds = 30;

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = cleanValue(provider);
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = cleanValue(apiKey);
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = cleanValue(model);
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = cleanValue(baseUrl);
    }

    private static String cleanValue(String raw) {
        if (raw == null) return "";
        String v = raw.trim();
        if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
            v = v.substring(1, v.length() - 1).trim();
        }
        return v;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank()
                && provider != null && !"none".equalsIgnoreCase(provider.trim());
    }
}
