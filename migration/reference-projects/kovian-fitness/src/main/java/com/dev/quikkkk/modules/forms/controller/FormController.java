package com.dev.quikkkk.modules.forms.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.forms.service.FormService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/forms")
public class FormController {
    private final FormService service;

    public FormController(FormService service) {
        this.service = service;
    }

    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    @GetMapping
    public List<Map<String,Object>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return service.list(principal);
    }

    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    @PostMapping
    public Map<String,Object> create(@AuthenticationPrincipal UserPrincipal principal, @RequestBody FormRequest request) {
        return service.create(principal, request.title(), request.description(), request.schemaJson());
    }

    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    @PutMapping("/{id}")
    public Map<String,Object> update(@AuthenticationPrincipal UserPrincipal principal, @PathVariable String id, @RequestBody FormRequest request) {
        return service.update(principal, id, request.title(), request.description(), request.schemaJson());
    }

    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    @PostMapping("/{id}/publish")
    public Map<String,Object> publish(@AuthenticationPrincipal UserPrincipal principal, @PathVariable String id) {
        return service.publish(principal, id);
    }

    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    @PostMapping("/{id}/assign")
    public Map<String,Object> assign(@AuthenticationPrincipal UserPrincipal principal, @PathVariable String id, @RequestBody AssignmentRequest request) {
        return service.assign(principal, id, request.clientId(), request.dueDate());
    }

    @PreAuthorize("hasRole('CLIENT')")
    @GetMapping("/assigned")
    public List<Map<String,Object>> assigned(@AuthenticationPrincipal UserPrincipal principal) {
        return service.assigned(principal);
    }

    @PreAuthorize("hasRole('CLIENT')")
    @PostMapping("/{id}/submissions")
    public Map<String,Object> submit(@AuthenticationPrincipal UserPrincipal principal, @PathVariable String id, @RequestBody SubmissionRequest request) {
        return service.submit(principal, id, request.assignmentId(), request.answersJson());
    }

    public record FormRequest(String title, String description, String schemaJson) {}
    public record AssignmentRequest(String clientId, String dueDate) {}
    public record SubmissionRequest(String assignmentId, String answersJson) {}
}
