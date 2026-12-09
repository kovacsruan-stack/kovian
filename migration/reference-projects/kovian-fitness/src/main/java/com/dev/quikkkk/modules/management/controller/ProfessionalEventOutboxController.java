package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.entity.ProfessionalEventOutboxStatus;
import com.dev.quikkkk.modules.management.service.ProfessionalEventOutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/professional/outbox") @RequiredArgsConstructor
public class ProfessionalEventOutboxController {
 private final ProfessionalEventOutboxService service;
 @GetMapping @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<Page<?>> list(@RequestParam(defaultValue="FAILED") ProfessionalEventOutboxStatus status,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="30") int size){return ResponseEntity.ok(service.list(status,page,size).map(e->new Item(e.getId(),e.getEventType(),e.getReferenceId(),e.getCorrelationId(),e.getStatus().name(),e.getAttempts(),e.getAvailableAt(),e.getProcessedAt(),e.getLastError(),e.getCreatedDate())));}
 @PostMapping("/{id}/reprocess") @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<Boolean> reprocess(@PathVariable String id){return ResponseEntity.ok(service.reprocess(id));}
 @GetMapping("/summary") @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<Summary> summary(){return ResponseEntity.ok(new Summary(service.count(ProfessionalEventOutboxStatus.PENDING),service.count(ProfessionalEventOutboxStatus.PROCESSING),service.count(ProfessionalEventOutboxStatus.FAILED),service.count(ProfessionalEventOutboxStatus.DEAD_LETTER),service.count(ProfessionalEventOutboxStatus.PROCESSED),service.readyCount()));}
 @GetMapping("/{id}/audit") @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<Page<?>> audit(@PathVariable String id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size){return ResponseEntity.ok(service.audit(id,page,size));}
 public record Summary(long pending,long processing,long failed,long deadLetter,long processed,long ready){} 
 public record Item(String id,String eventType,String referenceId,String correlationId,String status,int attempts,java.time.LocalDateTime availableAt,java.time.LocalDateTime processedAt,String lastError,java.time.LocalDateTime createdDate){}
}