package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.workout.dto.ExtraWorkoutDto;
import com.dev.quikkkk.modules.workout.entity.ExtraWorkout;
import com.dev.quikkkk.modules.workout.repository.IExtraWorkoutRepository;
import com.dev.quikkkk.modules.workout.service.IExtraWorkoutService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExtraWorkoutServiceImpl implements IExtraWorkoutService {
 private final IExtraWorkoutRepository repository; private final IClientProfileRepository clients; private final ITrainerProfileRepository trainers; private final SecurityUtils security; private final TrainerClientAccessPolicy trainerClientAccessPolicy;
 public ExtraWorkoutServiceImpl(IExtraWorkoutRepository repository,IClientProfileRepository clients,ITrainerProfileRepository trainers,SecurityUtils security,TrainerClientAccessPolicy trainerClientAccessPolicy){this.repository=repository;this.clients=clients;this.trainers=trainers;this.security=security;this.trainerClientAccessPolicy=trainerClientAccessPolicy;}
 @Override @Transactional(readOnly=true) public PageResponse<ExtraWorkoutDto> listForClient(String clientId,int page,int size){authorizeClient(clientId);var p=repository.findByClientIdOrderByCreatedDateDesc(clientId,PageRequest.of(page,size));return page(p);}
 @Override @Transactional(readOnly=true) public PageResponse<ExtraWorkoutDto> listForTrainer(int page,int size){if(security.isAdmin()){var p=repository.findAll(PageRequest.of(page,size));return page(p);}if(!security.isTrainer())throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);var trainer=trainers.findTrainerProfileByUserId(security.getCurrentUserId()).orElseThrow(()->new BusinessException(ErrorCode.TRAINER_PROFILE_NOT_FOUND));var p=repository.findByTrainerIdOrderByCreatedDateDesc(trainer.getId(),PageRequest.of(page,size));return page(p);}
 @Override @Transactional public ExtraWorkoutDto create(ExtraWorkoutDto.Request request){if(!security.isTrainer()&&!security.isAdmin())throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);var trainer=trainers.findTrainerProfileByUserId(security.getCurrentUserId()).orElseThrow(()->new BusinessException(ErrorCode.TRAINER_PROFILE_NOT_FOUND));var client=clients.findById(request.clientId()).orElseThrow(()->new BusinessException(ErrorCode.CLIENT_PROFILE_NOT_FOUND));if(!security.isAdmin()&&!trainerClientAccessPolicy.hasOperationalAccess(security.getCurrentUserId(), client.getId()))throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);ExtraWorkout x=new ExtraWorkout();x.setTrainer(trainer);x.setClient(client);x.setTitle(request.title());x.setDescription(request.description());x.setAvailableFrom(request.availableFrom());x.setAvailableUntil(request.availableUntil());x.setStatus("ACTIVE");return toDto(repository.save(x));}
 private void authorizeClient(String clientId){if(security.isAdmin())return;if(security.isClient()){var c=clients.findByUserId(security.getCurrentUserId()).orElseThrow(()->new BusinessException(ErrorCode.CLIENT_PROFILE_NOT_FOUND));if(!c.getId().equals(clientId))throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);return;}if(!trainerClientAccessPolicy.hasOperationalAccess(security.getCurrentUserId(), clientId))throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);}
 private PageResponse<ExtraWorkoutDto> page(org.springframework.data.domain.Page<ExtraWorkout> p){return PageResponse.<ExtraWorkoutDto>builder().content(p.getContent().stream().map(this::toDto).toList()).totalElements(p.getTotalElements()).totalPages(p.getTotalPages()).number(p.getNumber()).size(p.getSize()).build();}
 private ExtraWorkoutDto toDto(ExtraWorkout x){return new ExtraWorkoutDto(x.getId(),x.getClient().getId(),x.getTrainer().getId(),x.getTitle(),x.getDescription(),x.getWorkoutPlan()==null?null:x.getWorkoutPlan().getId(),x.getAvailableFrom(),x.getAvailableUntil(),x.getStatus());}
}
