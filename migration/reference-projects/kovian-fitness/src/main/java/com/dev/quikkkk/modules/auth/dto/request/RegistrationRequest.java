package com.dev.quikkkk.modules.auth.dto.request;

import com.dev.quikkkk.core.validation.NonDisposableEmail;
import com.dev.quikkkk.core.validation.PasswordMatches;
import com.dev.quikkkk.core.validation.ValidationPatterns;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@PasswordMatches
public class RegistrationRequest {
    @NotBlank(message = "VALIDATION.REGISTRATION.EMAIL.NOT_BLANK")
    @Size(max = 155, message = "VALIDATION.REGISTRATION.EMAIL.SIZE")
    @Pattern(regexp = ValidationPatterns.EMAIL_BASIC_REGEX, message = "VALIDATION.REGISTRATION.EMAIL.INVALID")
    @NonDisposableEmail(message = "VALIDATION.REGISTRATION.EMAIL.DISPOSABLE")
    private String email;

    @Size(min = 8, max = 50, message = "VALIDATION.REGISTRATION.PASSWORD.SIZE")
    @Pattern(regexp = ValidationPatterns.PASSWORD_STRONG_REGEX, message = "VALIDATION.REGISTRATION.PASSWORD.WEAK")
    private String password;

    @NotBlank(message = "VALIDATION.REGISTRATION.CONFIRM_PASSWORD.NOT_BLANK")
    @Size(min = 8, max = 50, message = "VALIDATION.REGISTRATION.CONFIRM_PASSWORD.SIZE")
    private String confirmPassword;

    public RegistrationRequest() {
    }

    public RegistrationRequest(String email, String password, String confirmPassword) {
        this.email = email;
        this.password = password;
        this.confirmPassword = confirmPassword;
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String email;
        private String password;
        private String confirmPassword;

        public Builder email(String email) { this.email = email; return this; }
        public Builder password(String password) { this.password = password; return this; }
        public Builder confirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; return this; }
        public RegistrationRequest build() { return new RegistrationRequest(email, password, confirmPassword); }
    }
}
