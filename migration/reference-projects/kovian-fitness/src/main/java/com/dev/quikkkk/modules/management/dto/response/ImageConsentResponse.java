package com.dev.quikkkk.modules.management.dto.response;

import java.time.LocalDateTime;
public record ImageConsentResponse(boolean authorized,String scope,String version,LocalDateTime acceptedAt) {}
