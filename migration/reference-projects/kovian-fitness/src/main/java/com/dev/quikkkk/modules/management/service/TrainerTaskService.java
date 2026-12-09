package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.management.dto.TrainerTaskDtos;
import com.dev.quikkkk.modules.management.entity.TrainerTask;
import com.dev.quikkkk.modules.management.enums.TrainerTaskPriority;
import com.dev.quikkkk.modules.management.enums.TrainerTaskStatus;
import com.dev.quikkkk.modules.management.repository.ITrainerTaskRepository;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.*;

@Service
@RequiredArgsConstructor
public class TrainerTaskService {
 private final ITrainerTaskRepository repository;
 private final IClientProfileRepository clients;
 private final TrainerAttentionService attention;

 @Transactional(readOnly=true)
 public List<TrainerTaskDtos.Response> list(TrainerTaskStatus status){
  String userId=SecurityUtils.getCurrentUserId();
  List<TrainerTask> tasks=status==null?repository.findByAssignedToUserIdOrderByStatusAscPriorityAscDueAtAscCreatedDateDesc(userId):repository.findByAssignedToUserIdAndStatusOrderByPriorityAscDueAtAscCreatedDateDesc(userId,status);
  return tasks.stream().map(this::response).toList();
 }

 @Transactional
 public TrainerTaskDtos.Response create(TrainerTaskDtos.CreateRequest req){
  String userId=SecurityUtils.getCurrentUserId();
  ClientProfile client=resolveClient(req.clientId(),userId);
  TrainerTask task=new TrainerTask();
  task.setAssignedToUserId(userId); task.setClient(client); task.setTitle(req.title().trim());
  task.setDescription(req.description()==null?null:req.description().trim());
  task.setPriority(req.priority()==null?TrainerTaskPriority.MEDIUM:req.priority());
  task.setStatus(TrainerTaskStatus.OPEN); task.setDueAt(req.dueAt()); task.setCreatedBy(userId); task.setLastModifiedBy(userId);
  return response(repository.save(task));
 }

 @Transactional
 public TrainerTaskDtos.Response updateStatus(String id,TrainerTaskStatus status){
  TrainerTask task=owned(id);
  if(status==null) return response(task);
  task.setStatus(status); task.setLastModifiedBy(SecurityUtils.getCurrentUserId());
  task.setCompletedAt(status==TrainerTaskStatus.COMPLETED?LocalDateTime.now():null);
  if(status!=TrainerTaskStatus.SNOOZED) task.setSnoozedUntil(null);
  return response(task);
 }

 @Transactional
 public TrainerTaskDtos.Response snooze(String id,LocalDateTime until){
  TrainerTask task=owned(id);
  task.setStatus(TrainerTaskStatus.SNOOZED); task.setSnoozedUntil(until); task.setLastModifiedBy(SecurityUtils.getCurrentUserId());
  return response(task);
 }

 @Transactional
 public int syncAttention(){
  String userId=SecurityUtils.getCurrentUserId();
  int created=0;
  for(var item:attention.getAttention(userId).items()){
   String key=item.type()+":"+item.clientId();
   if(repository.findByAssignedToUserIdAndSourceKey(userId,key).isPresent()) continue;
   TrainerTask task=new TrainerTask();
   task.setAssignedToUserId(userId); task.setClient(clients.findById(item.clientId()).orElse(null));
   task.setTitle(item.action()+": "+item.clientName()); task.setDescription(item.detail());
   task.setPriority("Alta".equals(item.priority())?TrainerTaskPriority.HIGH:TrainerTaskPriority.MEDIUM);
   task.setStatus(TrainerTaskStatus.OPEN); task.setSourceType("ATTENTION_CENTER"); task.setSourceKey(key);
   task.setCreatedBy(userId); task.setLastModifiedBy(userId); repository.save(task); created++;
  }
  return created;
 }

 private ClientProfile resolveClient(String clientId,String userId){
  if(clientId==null||clientId.isBlank()) return null;
  ClientProfile c=clients.findById(clientId).orElseThrow(()->new BusinessException(CLIENT_PROFILE_NOT_FOUND));
  if(SecurityUtils.isAdmin()) return c;
  if(!clients.findActiveIdsByTrainerUserId(userId).contains(clientId)) throw new BusinessException(TASK_FORBIDDEN);
  return c;
 }
 private TrainerTask owned(String id){
  TrainerTask t=repository.findById(id).orElseThrow(()->new BusinessException(TASK_NOT_FOUND));
  if(!SecurityUtils.isAdmin()&&!SecurityUtils.getCurrentUserId().equals(t.getAssignedToUserId())) throw new BusinessException(TASK_FORBIDDEN);
  return t;
 }
 private TrainerTaskDtos.Response response(TrainerTask t){
  String name=t.getClient()==null?null:(t.getClient().getFirstname()+" "+t.getClient().getLastname()).trim();
  return new TrainerTaskDtos.Response(t.getId(),t.getClient()==null?null:t.getClient().getId(),name,t.getTitle(),t.getDescription(),t.getPriority(),t.getStatus(),t.getSourceType(),t.getDueAt()==null?null:t.getDueAt().toString(),t.getSnoozedUntil()==null?null:t.getSnoozedUntil().toString(),t.getCompletedAt()==null?null:t.getCompletedAt().toString());
 }
}