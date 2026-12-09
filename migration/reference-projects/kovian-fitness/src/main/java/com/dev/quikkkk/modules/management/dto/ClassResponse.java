package com.dev.quikkkk.modules.management.dto;

import com.dev.quikkkk.modules.workout.enums.TrainingType;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ClassResponse(String id,String name,String description,TrainingType trainingType,List<DayOfWeek> daysOfWeek,DayOfWeek dayOfWeek,LocalTime startTime,Integer durationMinutes,Integer maxParticipants,long enrolled,boolean active,String trainerId,String trainerName,Integer recurrenceIntervalWeeks,LocalDate repeatUntil) {}
