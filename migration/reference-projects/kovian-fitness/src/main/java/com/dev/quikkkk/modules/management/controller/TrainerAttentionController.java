package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.service.TrainerAttentionService;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.management.service.TrainerAttentionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/trainer/attention")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
public class TrainerAttentionController {
 private final TrainerAttentionService service;
 @GetMapping public ResponseEntity<TrainerAttentionService.AttentionResponse> get(){return ResponseEntity.ok(service.getAttention(SecurityUtils.getCurrentUserId()));}
}