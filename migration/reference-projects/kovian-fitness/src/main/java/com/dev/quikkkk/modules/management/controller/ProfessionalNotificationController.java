package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.service.ProfessionalNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;

@RestController @RequestMapping("/api/v1/professional/notifications") @RequiredArgsConstructor
public class ProfessionalNotificationController {
 private final ProfessionalNotificationService service;
 @GetMapping @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<Page<ProfessionalNotificationService.NotificationResponse>> list(Authentication auth,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="30") int size){return ResponseEntity.ok(service.list(auth.getName(),page,size));}
 @GetMapping("/unread-count") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<Long> unread(Authentication auth){return ResponseEntity.ok(service.unreadCount(auth.getName()));}
 @GetMapping("/since")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<List<ProfessionalNotificationService.NotificationResponse>> since(Authentication auth,@RequestParam LocalDateTime since,@RequestParam(defaultValue="50") int limit){return ResponseEntity.ok(service.since(auth.getName(),since,limit));}
 @GetMapping("/unread")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<List<ProfessionalNotificationService.NotificationResponse>> unread(Authentication auth,@RequestParam(defaultValue="50") int limit){return ResponseEntity.ok(service.unread(auth.getName(),limit));}
 @GetMapping("/unread/groups")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<List<ProfessionalNotificationService.NotificationGroup>> unreadGroups(Authentication auth,@RequestParam(defaultValue="50") int limit){return ResponseEntity.ok(service.unreadGroups(auth.getName(),limit));}
 @PostMapping("/read-all")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<Integer> readAll(Authentication auth){return ResponseEntity.ok(service.markAllRead(auth.getName()));}
 @PatchMapping("/{id}/read") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<ProfessionalNotificationService.NotificationResponse> read(Authentication auth,@PathVariable String id){return ResponseEntity.ok(service.markRead(auth.getName(),id));}
}
