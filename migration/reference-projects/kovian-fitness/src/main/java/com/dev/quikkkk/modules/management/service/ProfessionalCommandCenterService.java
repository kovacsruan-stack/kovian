package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.IProfessionalFollowUpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.*;

@Service @RequiredArgsConstructor
public class ProfessionalCommandCenterService {
 private final IProfessionalFollowUpRepository followUps;
 private final ProfessionalNotificationService notifications;

 public CommandCenterSummary getSummary(String userId){
  long open=followUps.countOpenByAssignedTo(userId), due=followUps.countDueByAssignedTo(userId,LocalDateTime.now()), unread=notifications.unreadCount(userId);
  return new CommandCenterSummary(open,due,unread,open+unread,LocalDateTime.now());
 }
 public Page<FollowUpItem> getFollowUps(String userId,String status,String priority,String search,int page,int size){
  FollowUpStatus s=parseStatus(status); FollowUpPriority p=parsePriority(priority);
  String q=search==null||search.isBlank()?null:search.trim();
  return followUps.findCommandCenter(userId,s,p,q,PageRequest.of(Math.max(0,page),Math.max(1,Math.min(size,100))))
    .map(f->new FollowUpItem(f.getId(),f.getClient().getId(),f.getClient().getFirstname()+" "+f.getClient().getLastname(),f.getTitle(),f.getDescription(),f.getStatus().name(),f.getPriority().name(),f.getDueDate(),f.getAssignedTo(),isDue(f),f.getSourceCode()));
 }
 private boolean isDue(ProfessionalFollowUp f){return f.getDueDate()!=null && !f.getDueDate().isAfter(LocalDateTime.now()) && f.getStatus()!=FollowUpStatus.COMPLETED && f.getStatus()!=FollowUpStatus.CANCELLED;}
 private FollowUpStatus parseStatus(String v){if(v==null||v.isBlank())return null;return FollowUpStatus.valueOf(v.toUpperCase(Locale.ROOT));}
 private FollowUpPriority parsePriority(String v){if(v==null||v.isBlank())return null;return FollowUpPriority.valueOf(v.toUpperCase(Locale.ROOT));}
 public record CommandCenterSummary(long openFollowUps,long dueFollowUps,long unreadNotifications,long totalPending,LocalDateTime generatedAt){}
 public record FollowUpItem(String id,String clientId,String clientName,String title,String description,String status,String priority,LocalDateTime dueDate,String assignedTo,boolean due,String sourceCode){}
}