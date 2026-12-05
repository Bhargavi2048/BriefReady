package com.neuralnexus.briefready.dto;

public class AnalysisStats {

    private int confirmedCount;
    private int unclearCount;
    private int missingCount;
    private int downgradedCount;
    private int checklistCount;
    private int questionCount;

    public int getConfirmedCount() {
        return confirmedCount;
    }

    public void setConfirmedCount(int confirmedCount) {
        this.confirmedCount = confirmedCount;
    }

    public int getUnclearCount() {
        return unclearCount;
    }

    public void setUnclearCount(int unclearCount) {
        this.unclearCount = unclearCount;
    }

    public int getMissingCount() {
        return missingCount;
    }

    public void setMissingCount(int missingCount) {
        this.missingCount = missingCount;
    }

    public int getDowngradedCount() {
        return downgradedCount;
    }

    public void setDowngradedCount(int downgradedCount) {
        this.downgradedCount = downgradedCount;
    }

    public int getChecklistCount() {
        return checklistCount;
    }

    public void setChecklistCount(int checklistCount) {
        this.checklistCount = checklistCount;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(int questionCount) {
        this.questionCount = questionCount;
    }
}
