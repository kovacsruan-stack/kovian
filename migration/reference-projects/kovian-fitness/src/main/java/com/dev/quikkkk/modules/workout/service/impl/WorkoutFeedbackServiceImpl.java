package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import com.dev.quikkkk.modules.workout.dto.WorkoutFeedbackDto;
import com.dev.quikkkk.modules.workout.entity.WorkoutFeedback;
import com.dev.quikkkk.modules.workout.repository.IWorkoutFeedbackRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutExecutionSessionRepository;
import com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.modules.notification.dto.request.CreateNotificationRequest;
import com.dev.quikkkk.modules.notification.enums.NotificationPriority;
import com.dev.quikkkk.modules.notification.enums.NotificationType;
import com.dev.quikkkk.modules.notification.service.INotificationService;
import com.dev.quikkkk.modules.workout.service.IWorkoutFeedbackService;
import org.springframework.data.domain.PageRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class WorkoutFeedbackServiceImpl implements IWorkoutFeedbackService {
 private final IWorkoutFeedbackRepository repository;
 private final IClientProfileRepository clients;
 private final IWorkoutPlanRepository plans;
 private final IClientWorkoutPlanRepository assignments;
 private final ITrainingSessionRepository sessions;
 private final IWorkoutExecutionSessionRepository executions;
 private final SecurityUtils security;
 private final TrainerClientAccessPolicy trainerClientAccessPolicy;
 private final INotificationService notifications;

 public WorkoutFeedbackServiceImpl(IWorkoutFeedbackRepository repository,IClientProfileRepository clients,IWorkoutPlanRepository plans,IClientWorkoutPlanRepository assignments,ITrainingSessionRepository sessions,IWorkoutExecutionSessionRepository executions,SecurityUtils security,TrainerClientAccessPolicy trainerClientAccessPolicy,INotificationService notifications){
  this.repository=repository;this.clients=clients;this.plans=plans;this.assignments=assignments;this.sessions=sessions;this.executions=executions;this.security=security;this.trainerClientAccessPolicy=trainerClientAccessPolicy;this.notifications=notifications;
 }

 @Override
 @Transactional
 public WorkoutFeedbackDto create(WorkoutFeedbackDto.Request r){
  var currentClient=clients.findByUserId(security.getCurrentUserId())
      .orElseThrow(()->new BusinessException(ErrorCode.CLIENT_PROFILE_NOT_FOUND));
  if(!security.isClient()) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
  if(r.clientId()!=null && !r.clientId().isBlank() && !currentClient.getId().equals(r.clientId()))
   throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);

  var client=currentClient;
  boolean hasPlan=r.workoutPlanId()!=null&&!r.workoutPlanId().isBlank();
  boolean hasSession=r.trainingSessionId()!=null&&!r.trainingSessionId().isBlank();
  boolean hasExecution=r.executionSessionId()!=null&&!r.executionSessionId().isBlank();
  if(!hasPlan&&!hasSession&&!hasExecution) throw new BusinessException(ErrorCode.INVALID_REQUEST);

  WorkoutPlan plan=null;
  TrainingSession session=null;
  com.dev.quikkkk.modules.workout.entity.WorkoutExecutionSession execution=null;

  if(hasExecution){
   execution=executions.findById(r.executionSessionId())
       .orElseThrow(()->new BusinessException(ErrorCode.WORKOUT_LOG_ACCESS_DENIED));
   if(!execution.getClientWorkoutPlan().getClient().getId().equals(client.getId()))
    throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
   if(execution.getStatus()!=WorkoutExecutionStatus.COMPLETED)
    throw new BusinessException(ErrorCode.INVALID_REQUEST);
   if(repository.findFirstByExecutionSessionId(execution.getId()).isPresent())
    throw new BusinessException(ErrorCode.INVALID_REQUEST);
   plan=execution.getClientWorkoutPlan().getWorkoutPlan();
   if(hasPlan && !plan.getId().equals(r.workoutPlanId()))
    throw new BusinessException(ErrorCode.INVALID_REQUEST);
  }

  if(hasPlan){
   plan=plans.findById(r.workoutPlanId()).orElseThrow(()->new BusinessException(ErrorCode.WORKOUT_PLAN_NOT_FOUND));
   if(!assignments.existsByClientIdAndWorkoutPlanId(client.getId(),plan.getId()))
    throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
  }

  if(hasSession){
   session=sessions.findById(r.trainingSessionId()).orElseThrow(()->new BusinessException(ErrorCode.SESSION_NOT_FOUND));
   if(!session.getClients().stream().anyMatch(c->c.getId().equals(client.getId())))
    throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
   if(session.getEndTime()==null || session.getEndTime().isAfter(LocalDateTime.now()))
    throw new BusinessException(ErrorCode.INVALID_REQUEST);
  }

  var f=new WorkoutFeedback();
  f.setClient(client); f.setWorkoutPlan(plan); f.setTrainingSession(session); f.setExecutionSession(execution);
  f.setRating(r.rating()); f.setDifficulty(r.difficulty()); f.setEnergy(r.energy()); f.setComment(r.comment());
  WorkoutFeedback saved;
  try {
   saved=repository.save(f);
  } catch(DataIntegrityViolationException ex) {
   throw new BusinessException(ErrorCode.INVALID_REQUEST);
  }

  var recipient=session!=null
      ? session.getTrainer().getUser().getId()
      : plan!=null ? plan.getTrainer().getUser().getId() : null;
  if(recipient!=null){
   try{
    notifications.sendNotification(CreateNotificationRequest.builder()
      .recipientId(recipient).type(NotificationType.WORKOUT_FEEDBACK_RECEIVED).priority(NotificationPriority.NORMAL)
      .title("Novo feedback de treino").message("Um aluno enviou feedback sobre um treino.")
      .actionUrl("/alunos/"+client.getId()+"/360").referenceId(saved.getId()).referenceType("WORKOUT_FEEDBACK").build());
   } catch(RuntimeException ignored) {}
  }
  return toDto(saved);
 }

 @Override
 @Transactional(readOnly=true)
 public PageResponse<WorkoutFeedbackDto> list(String clientId,int page,int size){
  boolean ownClient=clients.findByUserId(security.getCurrentUserId()).map(c->c.getId().equals(clientId)).orElse(false);
  if(!security.isAdmin()&&!ownClient&&!trainerClientAccessPolicy.hasOperationalAccess(security.getCurrentUserId(),clientId))
   throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
  var p=repository.findByClientIdOrderByCreatedDateDescIdDesc(clientId,PageRequest.of(page,size));
  return PageResponse.<WorkoutFeedbackDto>builder().content(p.getContent().stream().map(this::toDto).toList()).totalElements(p.getTotalElements()).totalPages(p.getTotalPages()).number(p.getNumber()).size(p.getSize()).build();
 }

 private WorkoutFeedbackDto toDto(WorkoutFeedback f){
  return new WorkoutFeedbackDto(f.getId(),f.getClient().getId(),f.getWorkoutPlan()==null?null:f.getWorkoutPlan().getId(),f.getTrainingSession()==null?null:f.getTrainingSession().getId(),f.getExecutionSession()==null?null:f.getExecutionSession().getId(),f.getRating(),f.getDifficulty(),f.getEnergy(),f.getComment(),f.getCreatedDate());
 }
}
