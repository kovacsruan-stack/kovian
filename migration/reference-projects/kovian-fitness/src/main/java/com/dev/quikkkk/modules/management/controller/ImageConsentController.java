package com.dev.quikkkk.modules.management.controller;

import com.dev.quikkkk.modules.management.dto.response.ImageConsentResponse;
import com.dev.quikkkk.modules.management.service.ImageConsentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/image-consent")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class ImageConsentController {
    private final ImageConsentService service;

    @GetMapping
    public ResponseEntity<ImageConsentResponse> get() {
        return ResponseEntity.ok(service.getCurrent());
    }

    @PutMapping
    public ResponseEntity<ImageConsentResponse> set(@RequestParam boolean authorized) {
        return ResponseEntity.ok(service.setCurrent(authorized));
    }
}
