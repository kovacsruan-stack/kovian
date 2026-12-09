package com.dev.quikkkk.modules.ai.dto;

import jakarta.validation.constraints.Size;

public class AIMessageDraftRequest {
    @Size(max = 500, message = "Purpose must contain at most 500 characters")
    private String purpose;

    @Size(max = 100, message = "Tone must contain at most 100 characters")
    private String tone;

    public AIMessageDraftRequest() {
    }

    public AIMessageDraftRequest(String purpose, String tone) {
        this.purpose = purpose;
        this.tone = tone;
    }

    public String getPurpose() { return purpose; }
    public String getTone() { return tone; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public void setTone(String tone) { this.tone = tone; }
}
