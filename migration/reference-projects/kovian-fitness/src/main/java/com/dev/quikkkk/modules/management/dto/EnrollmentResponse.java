package com.dev.quikkkk.modules.management.dto;

import java.time.LocalDate;

public record EnrollmentResponse(String id,String clientId,String clientName,String planId,String planName,LocalDate startDate,LocalDate endDate,String status) {}
