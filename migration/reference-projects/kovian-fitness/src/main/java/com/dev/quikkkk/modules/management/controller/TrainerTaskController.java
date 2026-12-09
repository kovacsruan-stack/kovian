package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.dto.TrainerTaskDtos;
import com.dev.quikkkk.modules.management.enums.TrainerTaskStatus;
import com.dev.quikkkk.modules.management.service.TrainerTaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/trainer/tasks")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
public class TrainerTaskController {
 private final TrainerTaskService service;
 @GetMapping public ResponseEntity<List<TrainerTaskDtos.Response>> list(@RequestParam(required=false) TrainerTaskStatus status){return ResponseEntity.ok(service.list(status));}
 @PostMapping public ResponseEntity<TrainerTaskDtos.Response> create(@Valid @RequestBody TrainerTaskDtos.CreateRequest req){return ResponseEntity.ok(service.create(req));}
 @PatchMapping("/{id}/status") public ResponseEntity<TrainerTaskDtos.Response> status(@PathVariable String id,@Valid @RequestBody TrainerTaskDtos.StatusRequest req){return ResponseEntity.ok(service.updateStatus(id,req.status()));}
 @PostMapping("/{id}/snooze") public ResponseEntity<TrainerTaskDtos.Response> snooze(@PathVariable String id,@RequestBody TrainerTaskDtos.SnoozeRequest req){return ResponseEntity.ok(service.snooze(id,req.until()));}
 @PostMapping("/sync-attention") public ResponseEntity<Integer> syncAttention(){return ResponseEntity.ok(service.syncAttention());}
}