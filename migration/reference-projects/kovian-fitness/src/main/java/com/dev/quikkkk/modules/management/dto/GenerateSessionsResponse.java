package com.dev.quikkkk.modules.management.dto;

import java.time.LocalDate;
import java.util.List;

public record GenerateSessionsResponse(String classId,String className,LocalDate startDate,LocalDate endDate,int createdCount,List<String> sessionIds) {}
