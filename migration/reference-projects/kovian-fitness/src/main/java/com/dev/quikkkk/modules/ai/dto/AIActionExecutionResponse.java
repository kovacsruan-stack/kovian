package com.dev.quikkkk.modules.ai.dto;

public class AIActionExecutionResponse {
    private String code;
    private String status;
    private String message;
    private boolean requiresHumanReview;

    public AIActionExecutionResponse() {
    }

    public AIActionExecutionResponse(String code, String status, String message, boolean requiresHumanReview) {
        this.code = code;
        this.status = status;
        this.message = message;
        this.requiresHumanReview = requiresHumanReview;
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String code;
        private String status;
        private String message;
        private boolean requiresHumanReview;

        public Builder code(String code) { this.code = code; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder message(String message) { this.message = message; return this; }
        public Builder requiresHumanReview(boolean value) { this.requiresHumanReview = value; return this; }
        public AIActionExecutionResponse build() {
            return new AIActionExecutionResponse(code, status, message, requiresHumanReview);
        }
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public boolean isRequiresHumanReview() { return requiresHumanReview; }
    public void setRequiresHumanReview(boolean requiresHumanReview) { this.requiresHumanReview = requiresHumanReview; }
}
