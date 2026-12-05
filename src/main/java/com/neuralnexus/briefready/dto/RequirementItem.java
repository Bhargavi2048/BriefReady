package com.neuralnexus.briefready.dto;

public class RequirementItem {

    private String id;
    private String category;
    private String label;
    private String point;
    private String quote;
    private String reason;
    private String clarificationNeeded;
    private String question;
    private String priority;
    private String impactArea;
    private String downgradedFrom;
    private boolean needsReview;
    private String missingKey;

    public RequirementItem() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getPoint() {
        return point;
    }

    public void setPoint(String point) {
        this.point = point;
    }

    public String getQuote() {
        return quote;
    }

    public void setQuote(String quote) {
        this.quote = quote;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getClarificationNeeded() {
        return clarificationNeeded;
    }

    public void setClarificationNeeded(String clarificationNeeded) {
        this.clarificationNeeded = clarificationNeeded;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getImpactArea() {
        return impactArea;
    }

    public void setImpactArea(String impactArea) {
        this.impactArea = impactArea;
    }

    public String getDowngradedFrom() {
        return downgradedFrom;
    }

    public void setDowngradedFrom(String downgradedFrom) {
        this.downgradedFrom = downgradedFrom;
    }

    public boolean isNeedsReview() {
        return needsReview;
    }

    public void setNeedsReview(boolean needsReview) {
        this.needsReview = needsReview;
    }

    public String getMissingKey() {
        return missingKey;
    }

    public void setMissingKey(String missingKey) {
        this.missingKey = missingKey;
    }
}
