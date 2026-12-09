package com.dev.quikkkk.modules.app.dto.response;

import com.dev.quikkkk.modules.app.dto.enums.ProfileStatus;
import com.dev.quikkkk.modules.user.dto.response.UserResponse;

import java.util.Set;

public class AppBootstrapResponse {
    private UserResponse user;
    private Set<String> roles;
    private ProfileStatus profileStatus;
    private boolean onboardingRequired;
    private Set<String> permissions;

    public AppBootstrapResponse() {
    }

    public AppBootstrapResponse(UserResponse user, Set<String> roles, ProfileStatus profileStatus, boolean onboardingRequired, Set<String> permissions) {
        this.user = user;
        this.roles = roles;
        this.profileStatus = profileStatus;
        this.onboardingRequired = onboardingRequired;
        this.permissions = permissions;
    }

    public UserResponse getUser() { return user; }
    public void setUser(UserResponse user) { this.user = user; }
    public Set<String> getRoles() { return roles; }
    public void setRoles(Set<String> roles) { this.roles = roles; }
    public ProfileStatus getProfileStatus() { return profileStatus; }
    public void setProfileStatus(ProfileStatus profileStatus) { this.profileStatus = profileStatus; }
    public boolean isOnboardingRequired() { return onboardingRequired; }
    public void setOnboardingRequired(boolean onboardingRequired) { this.onboardingRequired = onboardingRequired; }
    public Set<String> getPermissions() { return permissions; }
    public void setPermissions(Set<String> permissions) { this.permissions = permissions; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UserResponse user;
        private Set<String> roles;
        private ProfileStatus profileStatus;
        private boolean onboardingRequired;
        private Set<String> permissions;
        public Builder user(UserResponse user) { this.user = user; return this; }
        public Builder roles(Set<String> roles) { this.roles = roles; return this; }
        public Builder profileStatus(ProfileStatus profileStatus) { this.profileStatus = profileStatus; return this; }
        public Builder onboardingRequired(boolean onboardingRequired) { this.onboardingRequired = onboardingRequired; return this; }
        public Builder permissions(Set<String> permissions) { this.permissions = permissions; return this; }
        public AppBootstrapResponse build() { return new AppBootstrapResponse(user, roles, profileStatus, onboardingRequired, permissions); }
    }
}
