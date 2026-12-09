package com.dev.quikkkk.modules.ai.dto;

public class AIInsightResponse {
    private String type;
    private String title;
    private String content;
    private String model;
    private boolean generatedByAI;
    private String reviewId;
    private String reviewStatus;

    public AIInsightResponse() {
    }

    public AIInsightResponse(String type, String title, String content, String model, boolean generatedByAI) {
        this.type = type; this.title = title; this.content = content; this.model = model; this.generatedByAI = generatedByAI;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String type;
        private String title;
        private String content;
        private String model;
        private boolean generatedByAI;

        public Builder type(String type) { this.type = type; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder content(String content) { this.content = content; return this; }
        public Builder model(String model) { this.model = model; return this; }
        public Builder generatedByAI(boolean generatedByAI) { this.generatedByAI = generatedByAI; return this; }

        public AIInsightResponse build() {
            return new AIInsightResponse(type, title, content, model, generatedByAI);
        }
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public boolean isGeneratedByAI() { return generatedByAI; }
    public String getReviewId() { return reviewId; }
    public void setReviewId(String reviewId) { this.reviewId = reviewId; }
    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }
    public void setGeneratedByAI(boolean generatedByAI) { this.generatedByAI = generatedByAI; }
}
