package com.neuralnexus.briefready.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ChatRequest {

    @NotBlank(message = "Please enter a question for the assistant.")
    @Size(max = 1500, message = "Message must not exceed 1500 characters.")
    private String message;

    private String targetLanguage = "auto";
    private ChatContext context;

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getTargetLanguage() {
        return targetLanguage;
    }

    public void setTargetLanguage(String targetLanguage) {
        this.targetLanguage = targetLanguage;
    }

    public ChatContext getContext() {
        return context;
    }

    public void setContext(ChatContext context) {
        this.context = context;
    }

    public static class ChatContext {
        private String originalText;
        private List<RequirementItem> items;
        private DraftBrief brief;
        private List<ClientQuestion> questions;

        public String getOriginalText() {
            return originalText;
        }

        public void setOriginalText(String originalText) {
            this.originalText = originalText;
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

        public List<ClientQuestion> getQuestions() {
            return questions;
        }

        public void setQuestions(List<ClientQuestion> questions) {
            this.questions = questions;
        }
    }
}
