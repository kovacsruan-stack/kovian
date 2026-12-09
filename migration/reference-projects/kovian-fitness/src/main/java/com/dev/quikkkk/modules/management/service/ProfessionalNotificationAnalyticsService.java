package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.repository.IProfessionalNotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service @RequiredArgsConstructor
public class ProfessionalNotificationAnalyticsService {
 private final IProfessionalNotificationRepository repository;
 @Transactional(readOnly=true)
 public Analytics get(String userId,int days){
  int safe=Math.max(1,Math.min(days,90)); var from=LocalDateTime.now().minusDays(safe);
  var rows=repository.countByTypeSince(userId,from);
  long total=rows.stream().mapToLong(r->((Number)r[1]).longValue()).sum();
  Map<String,Long> byType=new LinkedHashMap<>(); for(var r:rows)byType.put(String.valueOf(r[0]),((Number)r[1]).longValue());
  return new Analytics(safe,total,repository.countByRecipientUserIdAndReadAtIsNull(userId),byType);
 }
 public record Analytics(int days,long total,long unread,Map<String,Long> byType){}
}
