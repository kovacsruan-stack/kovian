package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.workout.dto.response.ExercisePerformanceDetailResponse;
import com.dev.quikkkk.modules.workout.dto.response.ExercisePerformanceSetResponse;
import com.dev.quikkkk.modules.workout.entity.WorkoutLog;
import com.dev.quikkkk.modules.workout.entity.WorkoutLogSet;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogSetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExercisePerformanceDetailService {
 private final IClientWorkoutPlanRepository assignmentRepository;
 private final IWorkoutLogRepository logRepository;
 private final IWorkoutLogSetRepository setRepository;

 @Transactional(readOnly=true)
 public ExercisePerformanceDetailResponse get(String assignmentId,String exerciseId,int sessionLimit){
  var assignment=assignmentRepository.findById(assignmentId).orElseThrow(()->new BusinessException(ErrorCode.CLIENT_ASSIGNMENT_NOT_FOUND));
  validateAccess(assignment);
  int limit=Math.max(1,Math.min(sessionLimit,50));
  var logs=logRepository.findByAssignmentIdAndExerciseId(assignmentId,exerciseId,PageRequest.of(0,limit)).getContent();
  if(logs.isEmpty()) return new ExercisePerformanceDetailResponse(assignmentId,exerciseId,null,0,0,0,null,null,null,null,null,null,null,null,null,"INSUFFICIENT_DATA",List.of());
  var setsByLog=setRepository.findByWorkoutLogIdInOrderByWorkoutLogIdAscSetNumberAsc(logs.stream().map(WorkoutLog::getId).toList()).stream().collect(Collectors.groupingBy(s->s.getWorkoutLog().getId()));
  List<ExercisePerformanceSetResponse> detailed=new ArrayList<>();
  for(WorkoutLog log:logs){
   for(WorkoutLogSet s:setsByLog.getOrDefault(log.getId(),List.of())){
    BigDecimal volume=volume(s.getWeightUsed(),s.getRepsCompleted());
    BigDecimal oneRm=epley(s.getWeightUsed(),s.getRepsCompleted());
    detailed.add(new ExercisePerformanceSetResponse(log.getId(),log.getWorkoutDate(),s.getSetNumber(),s.getRepsCompleted(),s.getWeightUsed(),s.getRpe(),s.getRir(),volume,oneRm,s.getNotes()));
   }
  }
  BigDecimal total=detailed.stream().map(ExercisePerformanceSetResponse::volumeKg).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add);
  BigDecimal bestLoad=detailed.stream().map(ExercisePerformanceSetResponse::weightUsed).filter(Objects::nonNull).max(BigDecimal::compareTo).orElse(null);
  Integer bestReps=detailed.stream().map(ExercisePerformanceSetResponse::repsCompleted).filter(Objects::nonNull).max(Integer::compareTo).orElse(null);
  BigDecimal bestVolume=detailed.stream().map(ExercisePerformanceSetResponse::volumeKg).filter(Objects::nonNull).max(BigDecimal::compareTo).orElse(null);
  BigDecimal bestOneRm=detailed.stream().map(ExercisePerformanceSetResponse::estimatedOneRepMaxKg).filter(Objects::nonNull).max(BigDecimal::compareTo).orElse(null);
  List<WorkoutLog> chronological=new ArrayList<>(logs);chronological.sort(Comparator.comparing(WorkoutLog::getWorkoutDate));
  Map<String,BigDecimal> sessionVolumes=new LinkedHashMap<>();
  for(WorkoutLog log:chronological) sessionVolumes.put(log.getId(),detailed.stream().filter(s->s.logId().equals(log.getId())).map(ExercisePerformanceSetResponse::volumeKg).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add));
  List<BigDecimal> volumes=new ArrayList<>(sessionVolumes.values());
  BigDecimal latest=volumes.isEmpty()?null:volumes.get(volumes.size()-1);
  BigDecimal previous=volumes.size()>1?volumes.get(volumes.size()-2):null;
  BigDecimal change=pct(previous,latest);
  BigDecimal latestLoad=latestAverageLoad(chronological,setsByLog);
  BigDecimal previousLoad=volumes.size()>1?averageLoad(chronological.get(chronological.size()-2),setsByLog.getOrDefault(chronological.get(chronological.size()-2).getId(),List.of())):null;
  BigDecimal loadChange=pct(previousLoad,latestLoad);
  String trend=trend(change,loadChange);
  return new ExercisePerformanceDetailResponse(assignmentId,exerciseId,logs.get(0).getExercise().getName(),logs.size(),detailed.size(),detailed.stream().map(ExercisePerformanceSetResponse::repsCompleted).filter(Objects::nonNull).mapToInt(Integer::intValue).sum(),scale(total),scale(bestLoad),bestReps,scale(bestVolume),scale(bestOneRm),scale(latest),scale(previous),change,loadChange,trend,detailed);
 }
 private void validateAccess(com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan a){
  if(SecurityUtils.isAdmin())return;
  String uid=SecurityUtils.getCurrentUserId();
  if(SecurityUtils.isClient() && uid.equals(a.getClient().getUser().getId()))return;
  if(SecurityUtils.isTrainer() && a.getWorkoutPlan().getTrainer()!=null && a.getWorkoutPlan().getTrainer().getUser()!=null && uid.equals(a.getWorkoutPlan().getTrainer().getUser().getId()))return;
  throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
 }
 private static BigDecimal volume(BigDecimal load,Integer reps){return load==null||reps==null?null:load.multiply(BigDecimal.valueOf(reps));}
 private static BigDecimal epley(BigDecimal load,Integer reps){return load==null||reps==null||reps<1?null:load.multiply(BigDecimal.ONE.add(BigDecimal.valueOf(reps).divide(BigDecimal.TEN,4,RoundingMode.HALF_UP)));}
 private static BigDecimal averageLoad(WorkoutLog log,List<WorkoutLogSet> sets){return sets.stream().map(WorkoutLogSet::getWeightUsed).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add).divide(BigDecimal.valueOf(Math.max(1,sets.stream().map(WorkoutLogSet::getWeightUsed).filter(Objects::nonNull).count())),2,RoundingMode.HALF_UP);}
 private static BigDecimal latestAverageLoad(List<WorkoutLog> logs,Map<String,List<WorkoutLogSet>> sets){return logs.isEmpty()?null:averageLoad(logs.get(logs.size()-1),sets.getOrDefault(logs.get(logs.size()-1).getId(),List.of()));}
 private static BigDecimal pct(BigDecimal oldV,BigDecimal newV){return oldV==null||oldV.compareTo(BigDecimal.ZERO)==0||newV==null?null:newV.subtract(oldV).multiply(BigDecimal.valueOf(100)).divide(oldV,2,RoundingMode.HALF_UP);}
 private static String trend(BigDecimal volume,BigDecimal load){if(volume==null&&load==null)return "INSUFFICIENT_DATA";BigDecimal x=volume!=null?volume:load;if(x.compareTo(BigDecimal.valueOf(5))>0)return "UP";if(x.compareTo(BigDecimal.valueOf(-5))<0)return "DOWN";return "STABLE";}
 private static BigDecimal scale(BigDecimal v){return v==null?null:v.setScale(2,RoundingMode.HALF_UP);}
}