package com.dev.quikkkk.modules.management.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateContractRequest(
        @NotBlank String title,
        @NotBlank String content,
        @NotBlank String version,
        String membershipId
) {}
