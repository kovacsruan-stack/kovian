package com.dev.quikkkk.modules.commercial.service.impl;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.commercial.dto.SalesPageDto;
import com.dev.quikkkk.modules.commercial.entity.SalesPage;
import com.dev.quikkkk.modules.commercial.repository.ISalesPageRepository;
import com.dev.quikkkk.modules.commercial.service.ISalesPageService;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service public class SalesPageServiceImpl implements ISalesPageService {
 private final ISalesPageRepository pages; private final ITrainerProfileRepository trainers; private final SecurityUtils security;
 public SalesPageServiceImpl(ISalesPageRepository pages,ITrainerProfileRepository trainers,SecurityUtils security){this.pages=pages;this.trainers=trainers;this.security=security;}
 @Override @Transactional(readOnly=true) public SalesPageDto publicBySlug(String slug){return pages.findBySlugAndPublishedTrue(slug).map(this::toDto).orElseThrow(()->new BusinessException(ErrorCode.FILE_NOT_FOUND));}
 @Override @Transactional(readOnly=true) public SalesPageDto mine(){if(!security.isTrainer()&&!security.isAdmin())throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);var trainer=trainers.findTrainerProfileByUserId(security.getCurrentUserId()).orElseThrow(()->new BusinessException(ErrorCode.TRAINER_PROFILE_NOT_FOUND));return pages.findByTrainerId(trainer.getId()).map(this::toDto).orElseThrow(()->new BusinessException(ErrorCode.FILE_NOT_FOUND));}
 @Override @Transactional public SalesPageDto upsert(SalesPageDto.Request r){if(!security.isTrainer()&&!security.isAdmin())throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);var trainer=trainers.findTrainerProfileByUserId(security.getCurrentUserId()).orElseThrow(()->new BusinessException(ErrorCode.TRAINER_PROFILE_NOT_FOUND));var page=pages.findByTrainerId(trainer.getId()).orElseGet(SalesPage::new);page.setTrainer(trainer);page.setSlug(r.slug());page.setTitle(r.title());page.setSubtitle(r.subtitle());page.setDescription(r.description());page.setPublished(r.published());page.setContactUrl(r.contactUrl());return toDto(pages.save(page));}
 private SalesPageDto toDto(SalesPage p){return new SalesPageDto(p.getId(),p.getTrainer().getId(),p.getSlug(),p.getTitle(),p.getSubtitle(),p.getDescription(),p.isPublished(),p.getContactUrl());}
}
