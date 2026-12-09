package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.dto.ExtraWorkoutDto;
import com.dev.quikkkk.modules.workout.service.IExtraWorkoutService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/workouts/extra") @Validated
public class ExtraWorkoutController {
 private final IExtraWorkoutService service;
 public ExtraWorkoutController(IExtraWorkoutService service){this.service=service;}
 @GetMapping("/client/{clientId}") @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')") public PageResponse<ExtraWorkoutDto> client(@PathVariable String clientId,@RequestParam(defaultValue="0") @Min(0) int page,@RequestParam(defaultValue="10") @Min(1) @Max(50) int size){return service.listForClient(clientId,page,size);}
 @GetMapping("/trainer") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')") public PageResponse<ExtraWorkoutDto> trainer(@RequestParam(defaultValue="0") @Min(0) int page,@RequestParam(defaultValue="10") @Min(1) @Max(50) int size){return service.listForTrainer(page,size);}
 @PostMapping @PreAuthorize("hasAnyRole('ADMIN','TRAINER')") public ExtraWorkoutDto create(@Valid @RequestBody ExtraWorkoutDto.Request request){return service.create(request);}
}
