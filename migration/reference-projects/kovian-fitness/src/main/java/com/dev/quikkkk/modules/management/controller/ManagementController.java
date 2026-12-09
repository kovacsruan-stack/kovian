package com.dev.quikkkk.modules.management.controller;

import com.dev.quikkkk.modules.management.dto.*;
import com.dev.quikkkk.modules.management.service.ClassManagementService;
import com.dev.quikkkk.modules.management.service.CommercialPlanManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/management")
public class ManagementController {
    private final CommercialPlanManagementService commercialPlanService;
    private final ClassManagementService classManagementService;

    public ManagementController(CommercialPlanManagementService commercialPlanService,
                                 ClassManagementService classManagementService) {
        this.commercialPlanService = commercialPlanService;
        this.classManagementService = classManagementService;
    }

    @GetMapping("/plans")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<List<PlanResponse>> getPlans() {
        return ResponseEntity.ok(commercialPlanService.getPlans());
    }

    @GetMapping("/plans/available")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<List<PlanResponse>> getAvailablePlans(@RequestParam(required = false) String trainerId) {
        return ResponseEntity.ok(commercialPlanService.getAvailablePlans(trainerId));
    }

    @PostMapping("/plans")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<PlanResponse> createPlan(@Valid @RequestBody CreatePlanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(commercialPlanService.createPlan(request));
    }

    @PutMapping("/plans/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<PlanResponse> updatePlan(@PathVariable String id, @Valid @RequestBody CreatePlanRequest request) {
        return ResponseEntity.ok(commercialPlanService.updatePlan(id, request));
    }

    @PatchMapping("/plans/{id}/active")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<PlanResponse> setPlanActive(@PathVariable String id, @RequestBody ActiveRequest request) {
        return ResponseEntity.ok(commercialPlanService.setPlanActive(id, request.active()));
    }

    @GetMapping("/classes")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<List<ClassResponse>> getClasses() {
        return ResponseEntity.ok(classManagementService.getClasses());
    }

    @PostMapping("/classes")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<ClassResponse> createClass(@Valid @RequestBody CreateClassRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(classManagementService.createClass(request));
    }

    @PatchMapping("/classes/{id}/active")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<ClassResponse> setClassActive(@PathVariable String id, @RequestBody ActiveRequest request) {
        return ResponseEntity.ok(classManagementService.setClassActive(id, request.active()));
    }

    @PostMapping("/classes/{classId}/sessions/generate")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<GenerateSessionsResponse> generateSessions(@PathVariable String classId,
                                                                       @Valid @RequestBody GenerateSessionsRequest request) {
        return ResponseEntity.ok(classManagementService.generateSessions(classId, request));
    }

    @GetMapping("/classes/{classId}/sessions")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<List<ClassSessionResponse>> getClassSessions(@PathVariable String classId,
                                                                         @RequestParam(required = false) LocalDate startDate,
                                                                         @RequestParam(required = false) LocalDate endDate) {
        return ResponseEntity.ok(classManagementService.getClassSessions(classId, startDate, endDate));
    }

    @PostMapping("/classes/{classId}/enrollments")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<EnrollmentResponse> enroll(@PathVariable String classId,
                                                      @Valid @RequestBody EnrollmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(classManagementService.enroll(classId, request));
    }

    @DeleteMapping("/classes/{classId}/enrollments/{clientId}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<Void> cancelEnrollment(@PathVariable String classId, @PathVariable String clientId) {
        classManagementService.cancelEnrollment(classId, clientId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/classes/{classId}/enrollments")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<List<EnrollmentResponse>> getEnrollments(@PathVariable String classId) {
        return ResponseEntity.ok(classManagementService.getEnrollments(classId));
    }
}
