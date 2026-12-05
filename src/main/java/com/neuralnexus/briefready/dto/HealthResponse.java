package com.neuralnexus.briefready.dto;

public class HealthResponse {

    private String status;
    private String aiMode;
    private String provider;
    private String model;
    private int maxRequestLength;

    public HealthResponse(String status, String aiMode, String provider, String model, int maxRequestLength) {
        this.status = status;
        this.aiMode = aiMode;
        this.provider = provider;
        this.model = model;
        this.maxRequestLength = maxRequestLength;
    }

    public String getStatus() {
        return status;
    }

    public String getAiMode() {
        return aiMode;
    }

    public String getProvider() {
        return provider;
    }

    public String getModel() {
        return model;
    }

    public int getMaxRequestLength() {
        return maxRequestLength;
    }
}
