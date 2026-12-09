package com.dev.quikkkk.modules.user.service;

import com.dev.quikkkk.modules.user.dto.request.UpdateAccountProfileRequest;
import com.dev.quikkkk.modules.user.dto.response.AccountProfileResponse;
import org.springframework.web.multipart.MultipartFile;

public interface IAccountProfileService {
    AccountProfileResponse getCurrentProfile();
    AccountProfileResponse updateCurrentProfile(UpdateAccountProfileRequest request);
    void uploadProfilePhoto(MultipartFile file);
    void deleteProfilePhoto();
    byte[] getProfilePhoto();
    String getProfilePhotoContentType();
}
