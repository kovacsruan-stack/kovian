package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.management.dto.response.ImageConsentResponse;
import com.dev.quikkkk.modules.management.entity.ImageConsent;
import com.dev.quikkkk.modules.management.repository.IImageConsentRepository;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ImageConsentService {
    private static final String VERSION = "1.0";
    private final IImageConsentRepository repository;
    private final IUserRepository userRepository;

    @Transactional(readOnly = true)
    public ImageConsentResponse getCurrent() {
        return repository.findTopByUserIdOrderByAcceptedAtDesc(SecurityUtils.getCurrentUserId())
                .map(c -> new ImageConsentResponse(c.isAuthorized(), c.getScope(), c.getVersion(), c.getAcceptedAt()))
                .orElse(new ImageConsentResponse(false, "IMAGE_AND_VOICE", "NONE", null));
    }

    @Transactional
    public ImageConsentResponse setCurrent(boolean authorized) {
        ImageConsent consent = new ImageConsent();
        consent.setUser(userRepository.findById(SecurityUtils.getCurrentUserId()).orElseThrow());
        consent.setAuthorized(authorized);
        consent.setScope("IMAGE_AND_VOICE");
        consent.setVersion(VERSION);
        consent.setAcceptedAt(LocalDateTime.now());
        repository.save(consent);
        return new ImageConsentResponse(consent.isAuthorized(), consent.getScope(), consent.getVersion(), consent.getAcceptedAt());
    }
}
