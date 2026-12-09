package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.repository.IAttendanceRepository;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import static com.dev.quikkkk.core.enums.ErrorCode.*;

@Service
@RequiredArgsConstructor
public class AdherenceService {
 private final IClientProfileRepository clients;
 private final IAttendanceRepository attendance;
 private final IClientWorkoutPlanRepository plans;

 @Transactional(readOnly=true)
 public AdherenceResponse get(String clientId,int days){
  if(clientId==null||clientId.isBlank()) throw new BusinessException(CLIENT_PROFILE_NOT_FOUND);
  if(!SecurityUtils.isAdmin()&&!clients.findActiveIdsByTrainerUserId(SecurityUtils.getCurrentUserId()).contains(clientId)) throw new BusinessException(TASK_FORBIDDEN);
  int window=Math.min(Math.max(days,7),90);
  LocalDateTime now=LocalDateTime.now(), from=now.minusDays(window-1).toLocalDate().atStartOfDay(), to=now.plusDays(1).toLocalDate().atStartOfDay();
  long actual=attendance.countByClientAndDateRange(clientId,from,to);
  List<ClientWorkoutPlan> active=plans.findByClientIdAndActiveTrue(clientId);
  int sessionsPerWeek=active.stream().map(ClientWorkoutPlan::getWorkoutPlan).filter(Objects::nonNull).mapToInt(p->Math.max(1,p.getSessionsPerWeek()==null?1:p.getSessionsPerWeek())).max().orElse(0);
  int expected=sessionsPerWeek==0?0:(int)Math.round(sessionsPerWeek*(window/7.0));
  double rate=expected==0?0:Math.min(100.0,actual*100.0/expected);
  List<LocalDate> dates=attendance.findAttendanceDatesByClientAndDateRange(clientId,from,to);
  Set<LocalDate> set=new HashSet<>(dates);
  int current=0,best=0,run=0;
  for(int i=0;i<window;i++){
   if(set.contains(now.toLocalDate().minusDays(i))){run++;best=Math.max(best,run);if(i==run-1)current=run;}
   else {if(i==0)current=0;run=0;}
  }
  return new AdherenceResponse(clientId,window,actual,expected,round(rate),current,best,dates);
 }
 private double round(double v){return Math.round(v*10.0)/10.0;}
 public record AdherenceResponse(String clientId,int windowDays,long completedSessions,int expectedSessions,double adherencePercent,int currentStreakDays,int bestStreakDays,List<LocalDate> activeDates){}
}