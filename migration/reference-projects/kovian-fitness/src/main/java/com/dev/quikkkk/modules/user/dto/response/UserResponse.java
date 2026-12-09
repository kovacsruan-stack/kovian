package com.dev.quikkkk.modules.user.dto.response;

import java.util.Set;

public class UserResponse {
    private String id;
    private String email;
    private boolean enabled;
    private Set<String> roles;
    private TrainerProfileResponse trainerProfile;
    private ClientProfileResponse clientProfile;

    public UserResponse() {
    }

    public UserResponse(String id, String email, boolean enabled, Set<String> roles, TrainerProfileResponse trainerProfile, ClientProfileResponse clientProfile) {
        this.id = id;
        this.email = email;
        this.enabled = enabled;
        this.roles = roles;
        this.trainerProfile = trainerProfile;
        this.clientProfile = clientProfile;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Set<String> getRoles() { return roles; }
    public void setRoles(Set<String> roles) { this.roles = roles; }
    public TrainerProfileResponse getTrainerProfile() { return trainerProfile; }
    public void setTrainerProfile(TrainerProfileResponse trainerProfile) { this.trainerProfile = trainerProfile; }
    public ClientProfileResponse getClientProfile() { return clientProfile; }
    public void setClientProfile(ClientProfileResponse clientProfile) { this.clientProfile = clientProfile; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String id;
        private String email;
        private boolean enabled;
        private Set<String> roles;
        private TrainerProfileResponse trainerProfile;
        private ClientProfileResponse clientProfile;
        public Builder id(String id) { this.id = id; return this; }
        public Builder email(String email) { this.email = email; return this; }
        public Builder enabled(boolean enabled) { this.enabled = enabled; return this; }
        public Builder roles(Set<String> roles) { this.roles = roles; return this; }
        public Builder trainerProfile(TrainerProfileResponse value) { this.trainerProfile = value; return this; }
        public Builder clientProfile(ClientProfileResponse value) { this.clientProfile = value; return this; }
        public UserResponse build() { return new UserResponse(id, email, enabled, roles, trainerProfile, clientProfile); }
    }
}
