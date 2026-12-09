package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.request.CheckInTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.request.CreateTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.request.RescheduleTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.response.CheckInResponse;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.dto.response.TrainingSessionResponse;
import com.dev.quikkkk.modules.workout.service.ITrainingSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
public class TrainingSessionController {
    private final ITrainingSessionService trainingSessionService;

    @PostMapping
    @PreAuthorize("hasRole('TRAINER')")
    public ResponseEntity<TrainingSessionResponse> createTrainingSession(@Valid @RequestBody CreateTrainingSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(trainingSessionService.createSession(request));
    }

    @PostMapping("/{session-id}/cancel")
    @PreAuthorize("hasRole('TRAINER')")
    public ResponseEntity<MessageResponse> cancelTrainingSession(@PathVariable("session-id") String sessionId) {
        return ResponseEntity.ok(trainingSessionService.cancelSession(sessionId));
    }

    @PostMapping("/{session-id}/join")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<MessageResponse> joinToSession(@PathVariable("session-id") String sessionId) {
        return ResponseEntity.ok(trainingSessionService.joinToSession(sessionId));
    }

    @PostMapping("/{session-id}/reschedule")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<MessageResponse> rescheduleBooking(@PathVariable("session-id") String sessionId, @Valid @RequestBody RescheduleTrainingSessionRequest request) { return ResponseEntity.ok(trainingSessionService.rescheduleBooking(sessionId, request)); }

    @DeleteMapping("/{session-id}/join")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<MessageResponse> cancelBooking(@PathVariable("session-id") String sessionId) {
        return ResponseEntity.ok(trainingSessionService.cancelBooking(sessionId));
    }

    @PostMapping("/{session-id}/check-in")
    @PreAuthorize("hasRole('TRAINER')")
    public ResponseEntity<CheckInResponse> checkIn(
            @PathVariable("session-id") String sessionId,
            @RequestBody @Valid CheckInTrainingSessionRequest request
    ) {
        return ResponseEntity.ok(trainingSessionService.checkIn(sessionId, request));
    }

    @GetMapping("/availability")
    @PreAuthorize("hasRole('TRAINER')")
    public ResponseEntity<java.util.List<TrainingSessionResponse>> availability(
            @RequestParam(required = false) LocalDateTime start,
            @RequestParam(required = false) LocalDateTime end) {
        return ResponseEntity.ok(trainingSessionService.getTrainerAvailability(start, end));
    }

    @GetMapping("/availability/slots")
    @PreAuthorize("hasRole('TRAINER')")
    public ResponseEntity<java.util.List<com.dev.quikkkk.modules.workout.dto.response.TrainerAvailabilitySlotResponse>> availabilitySlots(
            @RequestParam(required = false) LocalDateTime start,
            @RequestParam(required = false) LocalDateTime end,
            @RequestParam(defaultValue = "30") int slotMinutes,
            @RequestParam(defaultValue = "8") int dayStartHour,
            @RequestParam(defaultValue = "20") int dayEndHour) {
        return ResponseEntity.ok(trainingSessionService.getTrainerAvailabilitySlots(start, end, slotMinutes, dayStartHour, dayEndHour));
    }
    @GetMapping("/calendar.ics")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<byte[]> exportCalendar(
            @RequestParam(required = false) LocalDateTime start,
            @RequestParam(required = false) LocalDateTime end
    ) {
        byte[] body = trainingSessionService.exportCalendar(start, end).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/calendar; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"fithub-calendar.ics\"")
                .body(body);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<PageResponse<TrainingSessionResponse>> getAllTrainingSessions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(trainingSessionService.getTrainingSessions(page, size, search));
    }

    @PutMapping("/{session-id}")
    @PreAuthorize("hasRole('TRAINER')")
    public ResponseEntity<TrainingSessionResponse> updateTrainingSession(
            @Valid @RequestBody UpdateTrainingSessionRequest request,
            @PathVariable("session-id") String sessionId
    ) {
        return ResponseEntity.ok(trainingSessionService.updateSession(sessionId, request));
    }
}
