package com.neuralnexus.briefready.dto;

public class ChecklistItem {

    private String id;
    private String text;
    private String quote;
    private String category;
    private boolean done;

    public ChecklistItem() {
    }

    public ChecklistItem(String id, String text, String quote, String category, boolean done) {
        this.id = id;
        this.text = text;
        this.quote = quote;
        this.category = category;
        this.done = done;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getQuote() {
        return quote;
    }

    public void setQuote(String quote) {
        this.quote = quote;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }
}
