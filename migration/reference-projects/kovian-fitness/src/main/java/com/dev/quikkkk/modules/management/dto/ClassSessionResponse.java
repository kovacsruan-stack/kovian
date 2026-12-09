package com.dev.quikkkk.modules.management.dto;

import com.dev.quikkkk.modules.workout.enums.TrainingStatus;
import java.time.LocalDateTime;

public record ClassSessionResponse(String id,LocalDateTime startTime,LocalDateTime endTime,TrainingStatus status,int currentParticipants,int maxParticipants) {}
