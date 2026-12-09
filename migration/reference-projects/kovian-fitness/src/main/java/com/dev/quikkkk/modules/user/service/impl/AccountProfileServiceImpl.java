package com.dev.quikkkk.modules.user.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.dto.request.UpdateAccountProfileRequest;
import com.dev.quikkkk.modules.user.dto.response.AccountProfileResponse;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import com.dev.quikkkk.modules.user.service.IAccountProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Locale;

import static com.dev.quikkkk.core.enums.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Transactional
public class AccountProfileServiceImpl implements IAccountProfileService {
    private static final long MAX_PHOTO_BYTES = 5L * 1024 * 1024;

    private final IUserRepository userRepository;
    private final IClientProfileRepository clientProfileRepository;
    private final ITrainerProfileRepository trainerProfileRepository;

    @Override
    @Transactional(readOnly = true)
    public AccountProfileResponse getCurrentProfile() {
        return toResponse(currentUser());
    }

    @Override
    @CacheEvict(value = "users", allEntries = true)
    public AccountProfileResponse updateCurrentProfile(UpdateAccountProfileRequest request) {
        User user = currentUser();

        if (request.getContactEmail() != null) {
            user.setContactEmail(clean(request.getContactEmail()));
        }
        if (request.getPhone() != null) {
            String phone = normalizePhone(request.getPhone());
            user.setPhone(phone);
            updateClientPhoneIfPresent(user, phone);
        }
        if (request.getWhatsapp() != null) {
            user.setWhatsapp(normalizePhone(request.getWhatsapp()));
        }
        if (request.getInstagram() != null) {
            user.setInstagram(clean(request.getInstagram()));
        }
        if (request.getPreferredLanguage() != null) {
            user.setPreferredLanguage(clean(request.getPreferredLanguage()));
        }
        user.setPromotionalCommunication(request.isPromotionalCommunication());

        ClientProfile client = user.getClientProfile();
        TrainerProfile trainer = user.getTrainerProfile();

        if (client != null) {
            if (request.getFirstname() != null) client.setFirstname(clean(request.getFirstname()));
            if (request.getLastname() != null) client.setLastname(clean(request.getLastname()));
        }

        if (trainer != null) {
            if (request.getFirstname() != null) trainer.setFirstname(clean(request.getFirstname()));
            if (request.getLastname() != null) trainer.setLastname(clean(request.getLastname()));

            if (request.getCref() != null || request.getCrefState() != null) {
                String cref = request.getCref() != null ? clean(request.getCref()) : clean(trainer.getCref());
                String crefState = request.getCrefState() != null ? clean(request.getCrefState()) : clean(trainer.getCrefState());

                if (cref == null || cref.isBlank() || crefState == null || crefState.length() != 2) {
                    throw new BusinessException(VALIDATION_ERROR);
                }

                cref = cref.toUpperCase(Locale.ROOT);
                crefState = crefState.toUpperCase(Locale.ROOT);

                if (trainerProfileRepository.existsByCrefAndStateAndIdNot(cref, crefState, trainer.getId())) {
                    throw new BusinessException(VALIDATION_ERROR);
                }

                trainer.setCref(cref);
                trainer.setCrefState(crefState);
            }

            if (request.getProfessionalBio() != null) {
                trainer.setProfessionalBio(clean(request.getProfessionalBio()));
            }
            if (request.getProfessionalCity() != null) {
                trainer.setProfessionalCity(clean(request.getProfessionalCity()));
            }
        }

        if (client != null) clientProfileRepository.save(client);
        if (trainer != null) trainerProfileRepository.save(trainer);

        return toResponse(userRepository.save(user));
    }

    @Override
    @CacheEvict(value = "users", allEntries = true)
    public void uploadProfilePhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BusinessException(FILE_EMPTY);
        if (file.getSize() > MAX_PHOTO_BYTES) throw new BusinessException(FILE_STORAGE_FAILED);

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException(FILE_STORAGE_FAILED);
        }

        try {
            if (ImageIO.read(file.getInputStream()) == null) {
                throw new BusinessException(FILE_STORAGE_FAILED);
            }
            User user = currentUser();
            user.setProfilePhotoData(file.getBytes());
            user.setProfilePhotoContentType(contentType);
            userRepository.save(user);
        } catch (IOException e) {
            throw new BusinessException(FILE_STORAGE_FAILED);
        }
    }

    @Override
    @CacheEvict(value = "users", allEntries = true)
    public void deleteProfilePhoto() {
        User user = currentUser();
        user.setProfilePhotoData(null);
        user.setProfilePhotoContentType(null);
        userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getProfilePhoto() {
        return currentUser().getProfilePhotoData();
    }

    @Override
    @Transactional(readOnly = true)
    public String getProfilePhotoContentType() {
        return currentUser().getProfilePhotoContentType();
    }

    private void updateClientPhoneIfPresent(User user, String phone) {
        ClientProfile client = user.getClientProfile();
        if (client == null) return;

        if (clientProfileRepository.existsByPhoneAndIdNot(phone, client.getId())) {
            throw new BusinessException(VALIDATION_ERROR);
        }
        client.setPhone(phone);
    }

    private User currentUser() {
        String id = SecurityUtils.getCurrentUserId();
        if (id == null) throw new BusinessException(UNAUTHORIZED_USER);
        return userRepository.findById(id).orElseThrow(() -> new BusinessException(USER_NOT_FOUND));
    }

    private AccountProfileResponse toResponse(User user) {
        AccountProfileResponse response = new AccountProfileResponse();
        response.setUserId(user.getId());
        response.setEmail(user.getEmail());
        response.setEnabled(user.isEnabled());
        response.setRoles(user.getRoles() == null ? new ArrayList<>() : user.getRoles().stream().map(x -> x.getName()).toList());

        ClientProfile client = user.getClientProfile();
        TrainerProfile trainer = user.getTrainerProfile();

        response.setFirstname(client != null ? client.getFirstname() : trainer != null ? trainer.getFirstname() : null);
        response.setLastname(client != null ? client.getLastname() : trainer != null ? trainer.getLastname() : null);
        response.setPhone(user.getPhone() != null ? user.getPhone() : client != null ? client.getPhone() : null);
        response.setContactEmail(user.getContactEmail() != null ? user.getContactEmail() : user.getEmail());
        response.setWhatsapp(user.getWhatsapp());
        response.setInstagram(user.getInstagram());
        response.setPreferredLanguage(user.getPreferredLanguage());
        response.setPromotionalCommunication(user.isPromotionalCommunication());
        response.setProfilePhotoUrl(user.getProfilePhotoData() == null ? null : "/api/v1/users/me/profile-photo");

        if (trainer != null) {
            response.setCref(trainer.getCref());
            response.setCrefState(trainer.getCrefState());
            response.setProfessionalBio(trainer.getProfessionalBio());
            response.setProfessionalCity(trainer.getProfessionalCity());
        }

        return response;
    }

    private String clean(String value) {
        return value == null ? null : value.trim();
    }

    private String normalizePhone(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) throw new BusinessException(VALIDATION_ERROR);

        String digits = trimmed.replaceAll("[^0-9]", "");
        if (digits.length() < 10 || digits.length() > 15) {
            throw new BusinessException(VALIDATION_ERROR);
        }
        return trimmed.startsWith("+") ? "+" + digits : digits;
    }
}
