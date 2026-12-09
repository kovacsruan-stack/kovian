package com.dev.quikkkk.modules.management.dto;

import com.dev.quikkkk.modules.workout.enums.TrainingType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record CreateClassRequest(
        @NotBlank String name,
        String description,
        @NotNull TrainingType trainingType,
        DayOfWeek dayOfWeek,
        List<DayOfWeek> daysOfWeek,
        @NotNull LocalTime startTime,
        @NotNull @Positive Integer durationMinutes,
        @NotNull @Positive Integer maxParticipants,
        @NotBlank String trainerId,
        @Positive Integer recurrenceIntervalWeeks,
        LocalDate repeatUntil
) {}
