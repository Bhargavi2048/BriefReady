package com.neuralnexus.briefready.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AnalyzeRequest {

    @NotBlank(message = "Please paste a project request to analyse.")
    @Size(max = 5000, message = "Project request must not exceed 5000 characters.")
    private String text;

    private String language = "en";

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }
}
