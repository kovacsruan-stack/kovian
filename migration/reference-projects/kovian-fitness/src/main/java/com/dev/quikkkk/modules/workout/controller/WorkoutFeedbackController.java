package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.core.dto.PageResponse;
import io.micrometer.core.instrument.MeterRegistry;
import com.dev.quikkkk.modules.workout.dto.WorkoutFeedbackDto;
import com.dev.quikkkk.modules.workout.service.IWorkoutFeedbackService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/workouts/feedback") @Validated
public class WorkoutFeedbackController { private final IWorkoutFeedbackService service; private final MeterRegistry meters; public WorkoutFeedbackController(IWorkoutFeedbackService service, MeterRegistry meters){this.service=service;this.meters=meters;}
 @PostMapping @PreAuthorize("hasRole('CLIENT')") public WorkoutFeedbackDto create(@Valid @RequestBody WorkoutFeedbackDto.Request request){var response=service.create(request);meters.counter("teamrk.workout.feedback","operation","created").increment();return response;}
 @GetMapping("/client/{clientId}") @PreAuthorize("hasRole('ADMIN') || (hasRole('TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId))") public PageResponse<WorkoutFeedbackDto> list(@PathVariable String clientId,@RequestParam(defaultValue="0") @Min(0) int page,@RequestParam(defaultValue="10") @Min(1) @Max(50) int size){return service.list(clientId,page,size);}
}
