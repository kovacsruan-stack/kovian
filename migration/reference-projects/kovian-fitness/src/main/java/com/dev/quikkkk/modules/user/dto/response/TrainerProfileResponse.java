package com.dev.quikkkk.modules.user.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.util.Set;

public class TrainerProfileResponse {
    private String id;
    private String firstname;
    private String lastname;
    private Set<String> specializations;
    private int experienceYears;
    private String description;
    private String cref;
    private String crefState;
    private String professionalBio;
    private String professionalCity;
    private String profilePhotoUrl;
    private String coverPhotoUrl;
    private String publicHeadline;
    private String publicCtaLabel;
    private String publicCtaUrl;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    public TrainerProfileResponse() {
    }

    public TrainerProfileResponse(String id, String firstname, String lastname, Set<String> specializations,
                                  int experienceYears, String description, String cref, String crefState, String professionalBio, String professionalCity, LocalDateTime createdAt) {
        this.id = id;
        this.firstname = firstname;
        this.lastname = lastname;
        this.specializations = specializations;
        this.experienceYears = experienceYears;
        this.description = description;
        this.cref = cref; this.crefState = crefState; this.professionalBio = professionalBio; this.professionalCity = professionalCity;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getFirstname() { return firstname; }
    public void setFirstname(String firstname) { this.firstname = firstname; }
    public String getLastname() { return lastname; }
    public void setLastname(String lastname) { this.lastname = lastname; }
    public Set<String> getSpecializations() { return specializations; }
    public void setSpecializations(Set<String> specializations) { this.specializations = specializations; }
    public int getExperienceYears() { return experienceYears; }
    public void setExperienceYears(int experienceYears) { this.experienceYears = experienceYears; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCref() { return cref; } public void setCref(String value) { cref=value; }
    public String getCrefState() { return crefState; } public void setCrefState(String value) { crefState=value; }
    public String getProfessionalBio() { return professionalBio; } public void setProfessionalBio(String value) { professionalBio=value; }
    public String getProfessionalCity() { return professionalCity; } public void setProfessionalCity(String value) { professionalCity=value; } public void setProfilePhotoUrl(String value) { profilePhotoUrl=value; } public void setCoverPhotoUrl(String value) { coverPhotoUrl=value; } public void setPublicHeadline(String value) { publicHeadline=value; } public void setPublicCtaLabel(String value) { publicCtaLabel=value; } public void setPublicCtaUrl(String value) { publicCtaUrl=value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private String id;
        private String firstname;
        private String lastname;
        private Set<String> specializations;
        private int experienceYears;
        private String description, cref, crefState, professionalBio, professionalCity, profilePhotoUrl, coverPhotoUrl, publicHeadline, publicCtaLabel, publicCtaUrl;
        private LocalDateTime createdAt;
        public Builder id(String value) { this.id = value; return this; }
        public Builder firstname(String value) { this.firstname = value; return this; }
        public Builder lastname(String value) { this.lastname = value; return this; }
        public Builder specializations(Set<String> value) { this.specializations = value; return this; }
        public Builder experienceYears(int value) { this.experienceYears = value; return this; }
        public Builder description(String value) { this.description = value; return this; }
        public Builder cref(String value) { this.cref=value; return this; }
        public Builder crefState(String value) { this.crefState=value; return this; }
        public Builder professionalBio(String value) { this.professionalBio=value; return this; }
        public Builder professionalCity(String value) { this.professionalCity=value; return this; } public Builder profilePhotoUrl(String value) { this.profilePhotoUrl=value; return this; } public Builder coverPhotoUrl(String value) { this.coverPhotoUrl=value; return this; } public Builder publicHeadline(String value) { this.publicHeadline=value; return this; } public Builder publicCtaLabel(String value) { this.publicCtaLabel=value; return this; } public Builder publicCtaUrl(String value) { this.publicCtaUrl=value; return this; }
        public Builder createdAt(LocalDateTime value) { this.createdAt = value; return this; }
        public TrainerProfileResponse build() { TrainerProfileResponse out = new TrainerProfileResponse(id, firstname, lastname, specializations, experienceYears, description, cref, crefState, professionalBio, professionalCity, createdAt); out.setProfilePhotoUrl(profilePhotoUrl); out.setCoverPhotoUrl(coverPhotoUrl); out.setPublicHeadline(publicHeadline); out.setPublicCtaLabel(publicCtaLabel); out.setPublicCtaUrl(publicCtaUrl); return out; }
    }
}
