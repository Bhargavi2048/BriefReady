package com.neuralnexus.briefready.dto;

import java.util.ArrayList;
import java.util.List;

public class AnalyzeResponse {

    private String originalText;
    private String language;
    private String mode;
    private String provider;
    private String fallbackReason;
    private List<RequirementItem> items = new ArrayList<>();
    private DraftBrief brief;
    private List<ChecklistItem> checklist = new ArrayList<>();
    private List<ClientQuestion> questions = new ArrayList<>();
    private AnalysisStats stats;
    private List<String> validationLog = new ArrayList<>();

    public String getOriginalText() {
        return originalText;
    }

    public void setOriginalText(String originalText) {
        this.originalText = originalText;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getFallbackReason() {
        return fallbackReason;
    }

    public void setFallbackReason(String fallbackReason) {
        this.fallbackReason = fallbackReason;
    }

    public List<RequirementItem> getItems() {
        return items;
    }

    public void setItems(List<RequirementItem> items) {
        this.items = items;
    }

    public DraftBrief getBrief() {
        return brief;
    }

    public void setBrief(DraftBrief brief) {
        this.brief = brief;
    }

    public List<ChecklistItem> getChecklist() {
        return checklist;
    }

    public void setChecklist(List<ChecklistItem> checklist) {
        this.checklist = checklist;
    }

    public List<ClientQuestion> getQuestions() {
        return questions;
    }

    public void setQuestions(List<ClientQuestion> questions) {
        this.questions = questions;
    }

    public AnalysisStats getStats() {
        return stats;
    }

    public void setStats(AnalysisStats stats) {
        this.stats = stats;
    }

    public List<String> getValidationLog() {
        return validationLog;
    }

    public void setValidationLog(List<String> validationLog) {
        this.validationLog = validationLog;
    }
}
