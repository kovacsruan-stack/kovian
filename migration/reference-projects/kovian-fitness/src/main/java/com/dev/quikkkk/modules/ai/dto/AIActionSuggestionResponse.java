package com.dev.quikkkk.modules.ai.dto;

public class AIActionSuggestionResponse {
    private String code;
    private String title;
    private String description;
    private String actionType;
    private String route;
    private boolean requiresHumanReview;

    public AIActionSuggestionResponse() {
    }

    public AIActionSuggestionResponse(String code, String title, String description, String actionType, String route, boolean requiresHumanReview) {
        this.code = code;
        this.title = title;
        this.description = description;
        this.actionType = actionType;
        this.route = route;
        this.requiresHumanReview = requiresHumanReview;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String code;
        private String title;
        private String description;
        private String actionType;
        private String route;
        private boolean requiresHumanReview;

        public Builder code(String code) { this.code = code; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder actionType(String actionType) { this.actionType = actionType; return this; }
        public Builder route(String route) { this.route = route; return this; }
        public Builder requiresHumanReview(boolean requiresHumanReview) { this.requiresHumanReview = requiresHumanReview; return this; }

        public AIActionSuggestionResponse build() {
            return new AIActionSuggestionResponse(code, title, description, actionType, route, requiresHumanReview);
        }
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }
    public String getRoute() { return route; }
    public void setRoute(String route) { this.route = route; }
    public boolean isRequiresHumanReview() { return requiresHumanReview; }
    public void setRequiresHumanReview(boolean requiresHumanReview) { this.requiresHumanReview = requiresHumanReview; }
}
