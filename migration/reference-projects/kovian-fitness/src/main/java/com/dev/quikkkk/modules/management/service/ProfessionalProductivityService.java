package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.repository.IProfessionalFollowUpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.*;

@Service @RequiredArgsConstructor
public class ProfessionalProductivityService {
 private final IProfessionalFollowUpRepository followUps;
 public ProductivitySummary get(String userId){
  var now=LocalDateTime.now(); var today=now.toLocalDate().atStartOfDay(); var week=today.minusDays(6); var tomorrow=today.plusDays(1);
  long completedToday=followUps.countCompletedSince(userId,today);
  long completed7=followUps.countCompletedSince(userId,week);
  long dueToday=followUps.countDueBetween(userId,today,tomorrow);
  long due7=followUps.countDueBetween(userId,week,tomorrow);
  double completionRate=due7==0?0:Math.min(100.0,(completed7*100.0)/due7);
  return new ProductivitySummary(completedToday,completed7,dueToday,due7,Math.round(completionRate*10.0)/10.0,now);
 }
 public record ProductivitySummary(long completedToday,long completedLast7Days,long dueToday,long dueLast7Days,double completionRate,LocalDateTime generatedAt){}
}
