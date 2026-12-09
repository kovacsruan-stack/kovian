package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.request.CheckInTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.request.CreateTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.request.RescheduleTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.response.CheckInResponse;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.dto.response.TrainingSessionResponse;
import com.dev.quikkkk.modules.workout.dto.response.TrainerAvailabilitySlotResponse;

import java.time.LocalDateTime;

public interface ITrainingSessionService {
    TrainingSessionResponse createSession(CreateTrainingSessionRequest request);
    PageResponse<TrainingSessionResponse> getTrainingSessions(int page, int size, String search);
    TrainingSessionResponse updateSession(String sessionId, UpdateTrainingSessionRequest request);
    MessageResponse cancelSession(String sessionId);
    MessageResponse joinToSession(String sessionId);
    MessageResponse cancelBooking(String sessionId);
    MessageResponse rescheduleBooking(String sessionId, RescheduleTrainingSessionRequest request);
    CheckInResponse checkIn(String sessionId, CheckInTrainingSessionRequest request);
    String exportCalendar(LocalDateTime startInclusive, LocalDateTime endInclusive);
    java.util.List<TrainingSessionResponse> getTrainerAvailability(LocalDateTime startInclusive, LocalDateTime endInclusive);
    java.util.List<TrainerAvailabilitySlotResponse> getTrainerAvailabilitySlots(LocalDateTime startInclusive, LocalDateTime endInclusive, int slotMinutes, int dayStartHour, int dayEndHour);
}
