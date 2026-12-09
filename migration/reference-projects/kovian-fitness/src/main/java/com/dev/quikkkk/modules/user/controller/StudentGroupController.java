package com.dev.quikkkk.modules.user.controller;

import com.dev.quikkkk.modules.user.service.StudentGroupService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/student-groups")
@RequiredArgsConstructor
public class StudentGroupController {
    private final StudentGroupService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<java.util.List<StudentGroupService.StudentGroupResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> create(@Valid @RequestBody StudentGroupService.CreateStudentGroupRequest request) {
        StudentGroupService.CreateResult result = service.create(request);
        if (result.conflict()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(java.util.Map.of("error", "Já existe um grupo com esse nome."));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(result.response());
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StudentGroupService.StudentGroupResponse> setActive(
            @PathVariable String id, @RequestBody ActiveRequest request) {
        return ResponseEntity.ok(service.setActive(id, request.active()));
    }

    public record ActiveRequest(boolean active) {}
}
