package com.neuralnexus.briefready.dto;

public class ChatResponse {

    private String reply;
    private String detectedLanguage;
    private String mode;
    private String fallbackReason;

    public ChatResponse() {
    }

    public ChatResponse(String reply, String detectedLanguage, String mode, String fallbackReason) {
        this.reply = reply;
        this.detectedLanguage = detectedLanguage;
        this.mode = mode;
        this.fallbackReason = fallbackReason;
    }

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

    public String getDetectedLanguage() {
        return detectedLanguage;
    }

    public void setDetectedLanguage(String detectedLanguage) {
        this.detectedLanguage = detectedLanguage;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getFallbackReason() {
        return fallbackReason;
    }

    public void setFallbackReason(String fallbackReason) {
        this.fallbackReason = fallbackReason;
    }
}
