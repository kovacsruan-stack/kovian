package com.dev.quikkkk.modules.user.service.impl;

import com.dev.quikkkk.modules.user.dto.request.CreateClientProfileRequest;
import com.dev.quikkkk.modules.user.dto.request.CreateStudentAdminRequest;
import com.dev.quikkkk.modules.user.dto.request.UpdateClientProfileRequest;
import com.dev.quikkkk.modules.user.dto.response.ClientProfileResponse;
import com.dev.quikkkk.modules.user.dto.response.CreateStudentAdminResponse;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.Role;
import com.dev.quikkkk.modules.user.entity.StudentGroup;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.user.enums.RoleName;
import com.dev.quikkkk.modules.user.mapper.ClientProfileMapper;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.modules.notification.service.IEmailService;
import com.dev.quikkkk.modules.auth.enums.TokenType;
import com.dev.quikkkk.modules.auth.service.IVerificationTokenService;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.repository.IRoleRepository;
import com.dev.quikkkk.modules.user.repository.IStudentGroupRepository;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import com.dev.quikkkk.modules.user.service.IClientProfileService;
import com.dev.quikkkk.core.utils.PaginationUtils;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.core.utils.ServiceUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_ALREADY_EXISTS;
import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_DEACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.EMAIL_ALREADY_EXISTS;
import static com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS;
import static com.dev.quikkkk.core.enums.ErrorCode.ROLE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.VALIDATION_ERROR;

@Service
@RequiredArgsConstructor
@Slf4j
public class ClientProfileServiceImpl implements IClientProfileService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String TEMP_PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%";

    private final IClientProfileRepository clientProfileRepository;
    private final ClientProfileMapper clientProfileMapper;
    private final MessageMapper messageMapper;
    private final ServiceUtils serviceUtils;
    private final IUserRepository userRepository;
    private final IRoleRepository roleRepository;
    private final IStudentGroupRepository studentGroupRepository;
    private final PasswordEncoder passwordEncoder;
    private final IEmailService emailService;
    private final IVerificationTokenService verificationTokenService;

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "clientProfiles", key = "'current:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId()"),
            @CacheEvict(value = "users", allEntries = true),
            @CacheEvict(value = "lists", allEntries = true)
    })
    public ClientProfileResponse createClientProfile(CreateClientProfileRequest request) {
        User user = getCurrentUser();
        if (user.getClientProfile() != null) throw new BusinessException(CLIENT_PROFILE_ALREADY_EXISTS);
        ClientProfile profile = clientProfileMapper.toEntity(request, user);
        user.setClientProfile(profile);
        clientProfileRepository.save(profile);
        log.info("Client profile created: {}", profile.getId());
        return clientProfileMapper.toResponse(profile);
    }

    @Override
    @Transactional
    public CreateStudentAdminResponse createStudentByManagement(CreateStudentAdminRequest request) {
        if (!SecurityUtils.isAdmin() && !SecurityUtils.isTrainer()) throw new BusinessException(FORBIDDEN_ACCESS);

        final String actorUserId = SecurityUtils.getCurrentUserId();
        if (actorUserId == null || actorUserId.isBlank()) throw new BusinessException(FORBIDDEN_ACCESS);

        final String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        final String phone = normalizePhone(request.getPhone());
        if (userRepository.existsByEmailIgnoreCase(email)) throw new BusinessException(EMAIL_ALREADY_EXISTS);
        validateManagementRequest(request, phone);
        if (clientProfileRepository.existsByPhone(phone)) throw new BusinessException(VALIDATION_ERROR);

        Role clientRole = roleRepository.findByName(RoleName.CLIENT.name())
                .orElseThrow(() -> new BusinessException(ROLE_NOT_FOUND));

        final String temporaryPassword = generateTemporaryPassword();
        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(temporaryPassword));
        user.setEnabled(true);
        user.setPhone(phone);
        user.setWhatsapp(phone);
        user.setContactEmail(email);
        user.setPreferredLanguage("pt-BR");
        user.setPromotionalCommunication(false);
        user.setRoles(new HashSet<>(Set.of(clientRole)));
        user.setCreatedBy(actorUserId);
        userRepository.save(user);

        final String guardianPhone = normalizeNullablePhone(request.getGuardianPhone());
        ClientProfile profile = ClientProfile.builder()
                .firstname(request.getFirstname().trim())
                .lastname(request.getLastname().trim())
                .phone(phone)
                .birthdate(request.getBirthdate())
                .gender(request.getGender())
                .minor(Boolean.TRUE.equals(request.getMinor()))
                .countryCode(request.getCountryCode().trim().toUpperCase(Locale.ROOT))
                .studentGroupId(normalizeNullable(request.getStudentGroupId()))
                .guardianName(normalizeNullable(request.getGuardianName()))
                .guardianPhone(guardianPhone)
                .guardianBirthdate(request.getGuardianBirthdate())
                .active(true)
                .user(user)
                .createdBy(actorUserId)
                .build();

        user.setClientProfile(profile);
        clientProfileRepository.save(profile);
        String passwordSetupToken = verificationTokenService.createVerificationCode(TokenType.PASSWORD_RESET, user.getId());
        emailService.sendForgotPasswordEmail(email, passwordSetupToken);

        log.info("Student created by management: clientId={}, email={}, actorUserId={}", profile.getId(), email, actorUserId);
        return new CreateStudentAdminResponse(clientProfileMapper.toResponse(profile), email, true);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "clientProfiles", key = "'current:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId()", sync = true)
    public ClientProfileResponse getClientProfile() {
        User user = getCurrentUser();
        ClientProfile profile = clientProfileRepository.findByUserId(user.getId()).orElseThrow(() -> new BusinessException(CLIENT_PROFILE_NOT_FOUND));
        log.info("Getting client profile for user: {}", user.getId());
        ensureProfileIsActive(profile);
        return clientProfileMapper.toResponse(profile);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'clients:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId() + ':' + #page + ':' + #size + ':' + (#search != null ? #search : 'all')")
    public PageResponse<ClientProfileResponse> getAllClientsProfile(int page, int size, String search) {
        log.info("Fetching client profiles page={}, size={}, search={}", page, size, search);
        Pageable pageable = PaginationUtils.createPageRequest(page, size);
        Page<ClientProfile> clientProfilePage = SecurityUtils.isAdmin()
                ? clientProfileRepository.findActiveWithOptionalSearch(search, pageable)
                : clientProfileRepository.findActiveWithOptionalSearchByTrainerUserId(
                        search,
                        SecurityUtils.getCurrentUserId(),
                        pageable);
        return PaginationUtils.toPageResponse(clientProfilePage, clientProfileMapper::toResponse);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "clientProfiles", key = "'current:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId()"),
            @CacheEvict(value = "lists", allEntries = true),
            @CacheEvict(value = "users", allEntries = true)
    })
    public MessageResponse updateClientProfile(UpdateClientProfileRequest request) {
        User user = getCurrentUser();
        ClientProfile profile = getClientProfileOrThrow(user);
        ensureProfileIsActive(profile);
        clientProfileMapper.update(profile, request);
        clientProfileRepository.save(profile);
        log.info("Client profile updated: {}", profile.getId());
        return messageMapper.message("Client profile updated");
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "clientProfiles", key = "'current:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId()"),
            @CacheEvict(value = "lists", allEntries = true),
            @CacheEvict(value = "users", allEntries = true)
    })
    public MessageResponse deactivateProfile() {
        User user = getCurrentUser();
        ClientProfile profile = getClientProfileOrThrow(user);
        ensureProfileIsActive(profile);
        profile.setActive(false);
        user.setEnabled(false);
        user.incrementCredentialVersion();
        clientProfileRepository.save(profile);
        userRepository.save(user);
        log.info("Client profile deactivated: {}", profile.getId());
        return messageMapper.message("Client profile deactivated");
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "clientProfiles", key = "'current:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId()"),
            @CacheEvict(value = "lists", allEntries = true),
            @CacheEvict(value = "users", allEntries = true)
    })
    public ClientProfileResponse clearProfile() {
        User user = getCurrentUser();
        ClientProfile profile = getClientProfileOrThrow(user);
        ensureProfileIsActive(profile);
        profile.clearPersonalData();
        profile.setActive(false);
        user.clearPersonalData();
        user.setEnabled(false);
        user.incrementCredentialVersion();
        clientProfileRepository.save(profile);
        userRepository.save(user);
        return clientProfileMapper.toResponse(profile);
    }

    @Transactional(propagation = Propagation.MANDATORY, readOnly = true)
    protected User getCurrentUser() {
        return serviceUtils.getUserByIdOrThrow(SecurityUtils.getCurrentUserId());
    }

    private void validateManagementRequest(CreateStudentAdminRequest request, String normalizedPhone) {
        if (request.getBirthdate() == null || request.getBirthdate().isAfter(LocalDate.now())) throw new BusinessException(VALIDATION_ERROR);
        if (request.getCountryCode() == null || request.getCountryCode().isBlank()) throw new BusinessException(VALIDATION_ERROR);
        if (normalizedPhone == null || normalizedPhone.length() < 10 || normalizedPhone.length() > 15) throw new BusinessException(VALIDATION_ERROR);
        if (Boolean.TRUE.equals(request.getMinor())) {
            if (isBlank(request.getGuardianName()) || isBlank(request.getGuardianPhone()) || request.getGuardianBirthdate() == null) throw new BusinessException(VALIDATION_ERROR);
            if (request.getGuardianBirthdate().isAfter(LocalDate.now())) throw new BusinessException(VALIDATION_ERROR);
            String guardianPhone = normalizePhone(request.getGuardianPhone());
            if (guardianPhone == null || guardianPhone.length() < 10 || guardianPhone.length() > 15) throw new BusinessException(VALIDATION_ERROR);
        }
        if (request.getStudentGroupId() != null && !request.getStudentGroupId().isBlank()) {
            StudentGroup group = studentGroupRepository.findById(request.getStudentGroupId()).orElseThrow(() -> new BusinessException(VALIDATION_ERROR));
            if (!group.isActive()) throw new BusinessException(VALIDATION_ERROR);
        }
    }

    private String normalizePhone(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return null;
        String digits = trimmed.replaceAll("[^0-9]", "");
        return trimmed.startsWith("+") ? "+" + digits : digits;
    }

    private String normalizeNullablePhone(String value) { return value == null || value.isBlank() ? null : normalizePhone(value); }
    private String generateTemporaryPassword() { StringBuilder password = new StringBuilder(14); for (int i = 0; i < 14; i++) password.append(TEMP_PASSWORD_CHARS.charAt(RANDOM.nextInt(TEMP_PASSWORD_CHARS.length()))); return password.toString(); }
    private String normalizeNullable(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private boolean isBlank(String value) { return value == null || value.isBlank(); }
    private ClientProfile getClientProfileOrThrow(User user) { if (user.getClientProfile() == null) throw new BusinessException(CLIENT_PROFILE_NOT_FOUND); return user.getClientProfile(); }
    private void ensureProfileIsActive(ClientProfile profile) { if (!profile.isActive()) throw new BusinessException(CLIENT_PROFILE_DEACTIVATED); }
}