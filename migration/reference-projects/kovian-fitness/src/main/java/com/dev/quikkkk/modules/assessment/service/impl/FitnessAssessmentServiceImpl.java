package com.dev.quikkkk.modules.assessment.service.impl;
import com.dev.quikkkk.modules.assessment.dto.FitnessAssessmentComparisonResponse;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.assessment.dto.FitnessAssessmentDto;
import com.dev.quikkkk.modules.assessment.dto.FitnessAssessmentComparisonResponse;
import com.dev.quikkkk.modules.assessment.entity.FitnessAssessment;
import com.dev.quikkkk.modules.assessment.repository.FitnessAssessmentRepository;
import com.dev.quikkkk.modules.assessment.service.FitnessAssessmentService;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service public class FitnessAssessmentServiceImpl implements FitnessAssessmentService {
 private final FitnessAssessmentRepository repository; private final IClientProfileRepository clientRepository; private final SecurityUtils securityUtils; private final TrainerClientAccessPolicy accessPolicy;
 public FitnessAssessmentServiceImpl(FitnessAssessmentRepository repository,IClientProfileRepository clientRepository,SecurityUtils securityUtils,TrainerClientAccessPolicy accessPolicy){this.repository=repository;this.clientRepository=clientRepository;this.securityUtils=securityUtils;this.accessPolicy=accessPolicy;}
 @Override @Transactional(readOnly=true) public PageResponse<FitnessAssessmentDto> list(String clientId,int page,int size){authorize(clientId);var result=repository.findByClientIdOrderByAssessmentDateDescIdDesc(clientId,PageRequest.of(page,size));return PageResponse.<FitnessAssessmentDto>builder().content(result.getContent().stream().map(this::toDto).toList()).totalElements(result.getTotalElements()).totalPages(result.getTotalPages()).number(result.getNumber()).size(result.getSize()).build();}
 @Override @Transactional(readOnly=true) public FitnessAssessmentDto latest(String clientId){authorize(clientId);return repository.findFirstByClientIdOrderByAssessmentDateDescIdDesc(clientId).map(this::toDto).orElseThrow(()->new BusinessException(ErrorCode.BODY_MEASUREMENT_NOT_FOUND));}
 @Override @Transactional public FitnessAssessmentDto create(FitnessAssessmentDto.Request r){if(!securityUtils.isTrainer()&&!securityUtils.isAdmin())throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);authorize(r.clientId());ClientProfile c=clientRepository.findById(r.clientId()).orElseThrow(()->new BusinessException(ErrorCode.CLIENT_PROFILE_NOT_FOUND));FitnessAssessment a=new FitnessAssessment();a.setClient(c);a.setAssessmentDate(r.assessmentDate());a.setAssessmentType(r.assessmentType());a.setProtocolName(r.protocolName());a.setHeightCm(r.heightCm());a.setWeightKg(r.weightKg());a.setBodyFatPercentage(r.bodyFatPercentage());a.setMuscleMassKg(r.muscleMassKg());a.setFlexibilityScore(r.flexibilityScore());a.setResistanceScore(r.resistanceScore());a.setStrengthScore(r.strengthScore());a.setPostureNotes(r.postureNotes());a.setPostureFrontNotes(r.postureFrontNotes());a.setPostureSideNotes(r.postureSideNotes());a.setPostureBackNotes(r.postureBackNotes());a.setNeuromotorTestName(r.neuromotorTestName());a.setNeuromotorResult(r.neuromotorResult());a.setNeuromotorNotes(r.neuromotorNotes());a.setAnamnesisNotes(r.anamnesisNotes());a.setParqCleared(r.parqCleared());a.setNotes(r.notes());return toDto(repository.save(a));}
 @Override @Transactional(readOnly=true) public FitnessAssessmentComparisonResponse compare(String clientId){authorize(clientId);var items=repository.findTop2ByClientIdOrderByAssessmentDateDescIdDesc(clientId);if(items.isEmpty())throw new BusinessException(ErrorCode.BODY_MEASUREMENT_NOT_FOUND);var current=items.get(0);var previous=items.size()>1?items.get(1):null;return new FitnessAssessmentComparisonResponse(clientId,previous==null?null:previous.getAssessmentDate(),current.getAssessmentDate(),metric(previous==null?null:previous.getWeightKg(),current.getWeightKg()),metric(previous==null?null:previous.getBodyFatPercentage(),current.getBodyFatPercentage()),metric(previous==null?null:previous.getMuscleMassKg(),current.getMuscleMassKg()),metric(previous==null?null:previous.getFlexibilityScore(),current.getFlexibilityScore()),metric(previous==null?null:previous.getResistanceScore(),current.getResistanceScore()),metric(previous==null?null:previous.getStrengthScore(),current.getStrengthScore()),bmi(previous),bmi(current));}
 private FitnessAssessmentComparisonResponse.Metric metric(Double p,Double c){return new FitnessAssessmentComparisonResponse.Metric(p,c,p==null||c==null?null:c-p);}
 private Double bmi(FitnessAssessment a){if(a==null||a.getHeightCm()==null||a.getWeightKg()==null||a.getHeightCm()<=0)return null;double h=a.getHeightCm()/100.0;return Math.round((a.getWeightKg()/(h*h))*100.0)/100.0;}

 private void authorize(String clientId){if(securityUtils.isAdmin())return;if(securityUtils.isClient()){var own=clientRepository.findByUserId(securityUtils.getCurrentUserId()).orElseThrow(()->new BusinessException(ErrorCode.CLIENT_PROFILE_NOT_FOUND));if(own.getId().equals(clientId))return;}if(securityUtils.isTrainer()&&accessPolicy.hasOperationalAccess(securityUtils.getCurrentUserId(),clientId))return;throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);}
 private FitnessAssessmentDto toDto(FitnessAssessment a){return new FitnessAssessmentDto(a.getId(),a.getClient().getId(),a.getAssessmentDate(),a.getAssessmentType(),a.getProtocolName(),a.getHeightCm(),a.getWeightKg(),a.getBodyFatPercentage(),a.getMuscleMassKg(),a.getFlexibilityScore(),a.getResistanceScore(),a.getStrengthScore(),a.getPostureNotes(),a.getPostureFrontNotes(),a.getPostureSideNotes(),a.getPostureBackNotes(),a.getNeuromotorTestName(),a.getNeuromotorResult(),a.getNeuromotorNotes(),a.getAnamnesisNotes(),a.isParqCleared(),a.getNotes());}
}
