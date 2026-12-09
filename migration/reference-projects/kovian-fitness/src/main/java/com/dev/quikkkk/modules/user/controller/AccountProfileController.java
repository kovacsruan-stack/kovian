package com.dev.quikkkk.modules.user.controller;

import com.dev.quikkkk.modules.user.dto.request.UpdateAccountProfileRequest;
import com.dev.quikkkk.modules.user.dto.response.AccountProfileResponse;
import com.dev.quikkkk.modules.user.service.IAccountProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class AccountProfileController {
    private final IAccountProfileService accountProfileService;
    @GetMapping("/profile") public ResponseEntity<AccountProfileResponse> getProfile(){return ResponseEntity.ok(accountProfileService.getCurrentProfile());}
    @PutMapping("/profile") public ResponseEntity<AccountProfileResponse> updateProfile(@Valid @RequestBody UpdateAccountProfileRequest request){return ResponseEntity.ok(accountProfileService.updateCurrentProfile(request));}
    @PostMapping(value="/profile-photo",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public ResponseEntity<Void> uploadPhoto(@RequestPart("file") MultipartFile file){accountProfileService.uploadProfilePhoto(file);return ResponseEntity.noContent().build();}
    @DeleteMapping("/profile-photo") public ResponseEntity<Void> deletePhoto(){accountProfileService.deleteProfilePhoto();return ResponseEntity.noContent().build();}
    @GetMapping("/profile-photo") public ResponseEntity<byte[]> getPhoto(){byte[] data=accountProfileService.getProfilePhoto();if(data==null)return ResponseEntity.notFound().build();String type=accountProfileService.getProfilePhotoContentType();return ResponseEntity.ok().cacheControl(CacheControl.noCache()).header(HttpHeaders.CONTENT_TYPE,type==null?MediaType.IMAGE_JPEG_VALUE:type).body(data);}
}
