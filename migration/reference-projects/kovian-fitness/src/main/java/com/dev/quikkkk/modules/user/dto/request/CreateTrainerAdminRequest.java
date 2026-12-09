package com.dev.quikkkk.modules.user.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateTrainerAdminRequest(
        @NotBlank @Email String email,
        @NotNull @Valid CreateTrainerProfileRequest profile
) {
    public CreateTrainerAdminRequest(String email, String ignoredTemporaryPassword, CreateTrainerProfileRequest profile) {
        this(email, profile);
    }
}