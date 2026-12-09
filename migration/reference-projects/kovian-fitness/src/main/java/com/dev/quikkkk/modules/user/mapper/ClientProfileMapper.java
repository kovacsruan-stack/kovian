package com.dev.quikkkk.modules.user.mapper;

import com.dev.quikkkk.modules.user.dto.request.CreateClientProfileRequest;
import com.dev.quikkkk.modules.user.dto.request.UpdateClientProfileRequest;
import com.dev.quikkkk.modules.user.dto.response.ClientProfileResponse;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.User;
import org.springframework.stereotype.Service;

@Service
public class ClientProfileMapper {
    public ClientProfile toEntity(CreateClientProfileRequest request, User user) {
        return ClientProfile.builder().firstname(request.getFirstname()).lastname(request.getLastname()).phone(request.getPhone()).birthdate(request.getBirthdate()).height(request.getHeight()).weight(request.getWeight()).dailyWaterTarget(request.getDailyWaterTarget()).gender(request.getGender()).user(user).createdBy("SYSTEM").active(true).build();
    }

    public ClientProfileResponse toResponse(ClientProfile profile) {
        return ClientProfileResponse.builder().id(profile.getId()).firstname(profile.getFirstname()).lastname(profile.getLastname()).phone(profile.getPhone()).birthdate(profile.getBirthdate()).height(profile.getHeight()).weight(profile.getWeight()).dailyWaterTarget(profile.getDailyWaterTarget()).gender(profile.getGender()).minor(profile.isMinor()).countryCode(profile.getCountryCode()).studentGroupId(profile.getStudentGroupId()).guardianName(profile.getGuardianName()).guardianPhone(profile.getGuardianPhone()).guardianBirthdate(profile.getGuardianBirthdate()).active(profile.isActive()).createdAt(profile.getCreatedDate()).build();
    }

    public void update(ClientProfile profile, UpdateClientProfileRequest request) {
        if (request.getFirstname() != null) profile.setFirstname(request.getFirstname()); if (request.getLastname() != null) profile.setLastname(request.getLastname()); if (request.getPhone() != null) profile.setPhone(request.getPhone()); if (request.getBirthdate() != null) profile.setBirthdate(request.getBirthdate()); if (request.getHeight() != null) profile.setHeight(request.getHeight()); if (request.getWeight() != null) profile.setWeight(request.getWeight()); if (request.getDailyWaterTarget() != null) profile.setDailyWaterTarget(request.getDailyWaterTarget()); if (request.getGender() != null) profile.setGender(request.getGender());
    }
}
