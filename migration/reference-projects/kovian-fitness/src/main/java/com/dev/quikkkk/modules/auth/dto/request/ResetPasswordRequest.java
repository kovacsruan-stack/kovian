package com.dev.quikkkk.modules.auth.dto.request;

import com.dev.quikkkk.core.validation.ValidationPatterns;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ResetPasswordRequest {
    @NotBlank(message = "VALIDATION.RESET_PASSWORD.TOKEN.NOT_BLANK")
    private String token;

    @Size(min = 8, max = 50, message = "VALIDATION.RESET_PASSWORD.PASSWORD.SIZE")
    @Pattern(regexp = ValidationPatterns.PASSWORD_STRONG_REGEX, message = "VALIDATION.RESET_PASSWORD.PASSWORD.WEAK")
    @NotBlank(message = "VALIDATION.RESET_PASSWORD.PASSWORD.NOT_BLANK")
    private String password;

    @NotBlank(message = "VALIDATION.RESET_PASSWORD.CONFIRM_PASSWORD.NOT_BLANK")
    @Size(min = 8, max = 50, message = "VALIDATION.RESET_PASSWORD.CONFIRM_PASSWORD.SIZE")
    private String confirmPassword;

    public ResetPasswordRequest() {}

    public ResetPasswordRequest(String token, String password, String confirmPassword) {
        this.token = token;
        this.password = password;
        this.confirmPassword = confirmPassword;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String token;
        private String password;
        private String confirmPassword;
        public Builder token(String value) { token = value; return this; }
        public Builder password(String value) { password = value; return this; }
        public Builder confirmPassword(String value) { confirmPassword = value; return this; }
        public ResetPasswordRequest build() { return new ResetPasswordRequest(token, password, confirmPassword); }
    }
}
