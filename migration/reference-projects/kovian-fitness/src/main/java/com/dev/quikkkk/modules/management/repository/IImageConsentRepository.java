package com.dev.quikkkk.modules.management.repository;

import com.dev.quikkkk.modules.management.entity.ImageConsent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface IImageConsentRepository extends JpaRepository<ImageConsent,String> {
    Optional<ImageConsent> findTopByUserIdOrderByAcceptedAtDesc(String userId);
}
