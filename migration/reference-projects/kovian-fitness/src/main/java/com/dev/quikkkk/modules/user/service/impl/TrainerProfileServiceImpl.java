package com.dev.quikkkk.modules.user.service.impl;

import com.dev.quikkkk.modules.user.dto.request.CreateTrainerProfileRequest;
import com.dev.quikkkk.modules.user.dto.request.UpdateTrainerProfileRequest;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.user.dto.response.TrainerProfileResponse;
import com.dev.quikkkk.modules.user.entity.Specialization;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.workout.enums.TrainingStatus;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.modules.user.mapper.TrainerProfileMapper;
import com.dev.quikkkk.modules.user.repository.ISpecializationRepository;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.modules.management.repository.ICommercialPlanRepository;
import com.dev.quikkkk.modules.user.service.ITrainerProfileService;
import com.dev.quikkkk.core.utils.PaginationUtils;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.core.utils.ServiceUtils;
import com.dev.quikkkk.modules.notification.service.IEmailService;
import com.dev.quikkkk.modules.auth.enums.TokenType;
import com.dev.quikkkk.modules.auth.service.IVerificationTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.dev.quikkkk.modules.user.dto.request.CreateTrainerAdminRequest;
import com.dev.quikkkk.modules.user.enums.RoleName;
import com.dev.quikkkk.modules.user.entity.Role;
import com.dev.quikkkk.modules.user.repository.IRoleRepository;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import static com.dev.quikkkk.core.enums.ErrorCode.EMAIL_ALREADY_EXISTS;
import static com.dev.quikkkk.core.enums.ErrorCode.ROLE_NOT_FOUND;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static com.dev.quikkkk.core.enums.ErrorCode.SPECIALIZATION_NOT_FOUND_OR_INACTIVE;
import static com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_ALREADY_EXISTS;
import static com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_DEACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_NOT_FOUND;

@Service
@RequiredArgsConstructor
@Slf4j
public class TrainerProfileServiceImpl implements ITrainerProfileService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String TEMP_PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%";

    private final ITrainerProfileRepository trainerProfileRepository;
    private final ISpecializationRepository specializationRepository;
    private final ITrainingSessionRepository trainingSessionRepository;
    private final ICommercialPlanRepository commercialPlanRepository;
    private final TrainerProfileMapper trainerProfileMapper;
    private final MessageMapper messageMapper;
    private final ServiceUtils serviceUtils;
    private final IRoleRepository roleRepository;
    private final IUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final IEmailService emailService;
    private final IVerificationTokenService verificationTokenService;

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "trainerProfiles", allEntries = true),
            @CacheEvict(value = "users", allEntries = true)
    })
    public TrainerProfileResponse createTrainerProfile(CreateTrainerProfileRequest request) {
        User user = getCurrentUser();
        if (user.getTrainerProfile() != null) {
            throw new BusinessException(TRAINER_PROFILE_ALREADY_EXISTS);
        }

        Set<Specialization> specializations = specializationRepository
                .findByIdInAndActiveTrue(request.getSpecializationIds());
        if (specializations.size() != request.getSpecializationIds().size()) {
            throw new BusinessException(SPECIALIZATION_NOT_FOUND_OR_INACTIVE);
        }

        TrainerProfile profile = trainerProfileMapper.toEntity(request, user, specializations);
        user.setTrainerProfile(profile);
        trainerProfileRepository.save(profile);

        log.info("Trainer profile created: {}", profile.getId());
        return trainerProfileMapper.toResponse(profile);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "trainerProfiles", allEntries = true),
            @CacheEvict(value = "users", allEntries = true),
            @CacheEvict(value = "lists", allEntries = true)
    })
    public TrainerProfileResponse createTrainerByAdmin(CreateTrainerAdminRequest request) {
        final String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(EMAIL_ALREADY_EXISTS);
        }

        Role trainerRole = roleRepository.findByName(RoleName.TRAINER.name())
                .orElseThrow(() -> new BusinessException(ROLE_NOT_FOUND));

        Set<Specialization> specializations = specializationRepository
                .findByIdInAndActiveTrue(request.profile().getSpecializationIds());
        if (specializations.size() != request.profile().getSpecializationIds().size()) {
            throw new BusinessException(SPECIALIZATION_NOT_FOUND_OR_INACTIVE);
        }

        final String actorUserId = SecurityUtils.getCurrentUserId();
        if (actorUserId == null || actorUserId.isBlank()) {
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS);
        }

        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(generateTemporaryPassword()));
        user.setEnabled(true);
        user.setPromotionalCommunication(false);
        user.setPreferredLanguage("pt-BR");
        user.setRoles(Set.of(trainerRole));
        user.setCreatedBy(actorUserId);
        userRepository.save(user);

        TrainerProfile profile = trainerProfileMapper.toEntity(request.profile(), user, specializations);
        user.setTrainerProfile(profile);
        trainerProfileRepository.save(profile);

        String passwordSetupToken = verificationTokenService.createVerificationCode(
                TokenType.PASSWORD_RESET,
                user.getId()
        );
        emailService.sendForgotPasswordEmail(email, passwordSetupToken);

        log.info("Trainer account created by admin: {}", profile.getId());
        return trainerProfileMapper.toResponse(profile);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "trainerProfiles", key = "'current:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId()")
    public TrainerProfileResponse getTrainerProfile() {
        User user = getCurrentUser();
        TrainerProfile profile = getTrainerProfileOrThrow(user);
        ensureProfileIsActive(profile);
        return trainerProfileMapper.toResponse(profile);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'trainers:' + #page + ':' + #size + ':' + (#search != null ? #search : 'all')")
    public PageResponse<TrainerProfileResponse> findAllTrainerProfiles(int page, int size, String search) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size);
        Page<TrainerProfile> trainerProfilePage = trainerProfileRepository.findActiveWithOptionalSearch(search, pageable);
        return PaginationUtils.toPageResponse(trainerProfilePage, trainerProfileMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "trainerProfiles", key = "'byId:' + #id")
    public TrainerProfileResponse getTrainerById(String id) {
        return trainerProfileRepository.findTrainerProfileById(id)
                .map(trainerProfileMapper::toResponse)
                .orElseThrow(() -> new BusinessException(TRAINER_PROFILE_NOT_FOUND));
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "trainerProfiles", allEntries = true),
            @CacheEvict(value = "lists", allEntries = true),
            @CacheEvict(value = "users", allEntries = true)
    })
    public TrainerProfileResponse updateTrainerProfile(UpdateTrainerProfileRequest request) {
        User user = getCurrentUser();
        TrainerProfile profile = getTrainerProfileOrThrow(user);
        ensureProfileIsActive(profile);

        Set<Specialization> specializations = null;
        if (request.getSpecializationIds() != null) {
            if (request.getSpecializationIds().isEmpty()) {
                throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.VALIDATION_ERROR);
            }
            specializations = specializationRepository.findByIdInAndActiveTrue(request.getSpecializationIds());
            if (specializations.size() != request.getSpecializationIds().size()) {
                throw new BusinessException(SPECIALIZATION_NOT_FOUND_OR_INACTIVE);
            }
        }

        trainerProfileMapper.update(profile, request, specializations);
        trainerProfileRepository.save(profile);
        return trainerProfileMapper.toResponse(profile);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "trainerProfiles", allEntries = true),
            @CacheEvict(value = "lists", allEntries = true),
            @CacheEvict(value = "users", allEntries = true)
    })
    public MessageResponse deactivateProfile() {
        User user = getCurrentUser();
        TrainerProfile profile = getTrainerProfileOrThrow(user);
        ensureProfileIsActive(profile);
        deactivateAccount(profile, user);
        return messageMapper.message("Trainer profile deactivated, future sessions cancelled");
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "trainerProfiles", allEntries = true),
            @CacheEvict(value = "lists", allEntries = true),
            @CacheEvict(value = "users", allEntries = true)
    })
    public TrainerProfileResponse clearProfile() {
        User user = getCurrentUser();
        TrainerProfile profile = getTrainerProfileOrThrow(user);
        ensureProfileIsActive(profile);

        deactivateAccount(profile, user);
        profile.clearPersonalData();
        trainerProfileRepository.save(profile);

        return trainerProfileMapper.toResponse(profile);
    }

    private void deactivateAccount(TrainerProfile profile, User user) {
        profile.setActive(false);
        user.setEnabled(false);
        user.incrementCredentialVersion();
        trainerProfileRepository.save(profile);
        userRepository.save(user);

        List<TrainingSession> scheduledSessions =
                trainingSessionRepository.findAllByTrainerIdAndStatusAndStartTimeAfter(
                        profile.getId(),
                        TrainingStatus.SCHEDULED,
                        LocalDateTime.now()
                );

        for (TrainingSession session : scheduledSessions) {
            session.setStatus(TrainingStatus.CANCELLED);
        }

        commercialPlanRepository.closePlansForTrainer(profile.getId());
        trainingSessionRepository.saveAll(scheduledSessions);
    }

    private String generateTemporaryPassword() {
        StringBuilder password = new StringBuilder(14);
        for (int i = 0; i < 14; i++) {
            password.append(TEMP_PASSWORD_CHARS.charAt(RANDOM.nextInt(TEMP_PASSWORD_CHARS.length())));
        }
        return password.toString();
    }

    private User getCurrentUser() {
        String userId = SecurityUtils.getCurrentUserId();
        return serviceUtils.getUserByIdOrThrow(userId);
    }

    private TrainerProfile getTrainerProfileOrThrow(User user) {
        return trainerProfileRepository.findByUserIdWithSpecializations(user.getId())
                .orElseThrow(() -> new BusinessException(TRAINER_PROFILE_NOT_FOUND));
    }

    private void ensureProfileIsActive(TrainerProfile profile) {
        if (!profile.isActive()) {
            throw new BusinessException(TRAINER_PROFILE_DEACTIVATED);
        }
    }
}