package com.dev.quikkkk.modules.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.HashSet;
import java.util.Set;

public class CreateTrainerProfileRequest {
    @NotBlank(message = "VALIDATION.CREATE.TRAINER.PROFILE.FIRST.NAME.NOT_BLANK")
    private String firstname;

    @NotBlank(message = "VALIDATION.CREATE.TRAINER.PROFILE.LAST.NAME.NOT_BLANK")
    private String lastname;

    @NotEmpty(message = "VALIDATION.CREATE.TRAINER.PROFILE.SPECIALIZATION.NOT_NULL")
    private Set<String> specializationIds = new HashSet<>();

    @Positive(message = "VALIDATION.CREATE.TRAINER.PROFILE.EXPERIENCE.YEARS.MUST.BE.POSITIVE")
    @NotNull(message = "VALIDATION.CREATE.TRAINER.PROFILE.EXPERIENCE.YEARS.NOT.BLANK")
    private int experienceYears;

    @NotBlank(message = "VALIDATION.CREATE.TRAINER.PROFILE.DESCRIPTION.NOT.BLANK")
    private String description;

    public CreateTrainerProfileRequest() {
    }

    public CreateTrainerProfileRequest(String firstname, String lastname, Set<String> specializationIds,
                                       int experienceYears, String description) {
        this.firstname = firstname;
        this.lastname = lastname;
        this.specializationIds = specializationIds;
        this.experienceYears = experienceYears;
        this.description = description;
    }

    public String getFirstname() { return firstname; }
    public void setFirstname(String firstname) { this.firstname = firstname; }
    public String getLastname() { return lastname; }
    public void setLastname(String lastname) { this.lastname = lastname; }
    public Set<String> getSpecializationIds() { return specializationIds; }
    public void setSpecializationIds(Set<String> specializationIds) { this.specializationIds = specializationIds; }
    public int getExperienceYears() { return experienceYears; }
    public void setExperienceYears(int experienceYears) { this.experienceYears = experienceYears; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private String firstname;
        private String lastname;
        private Set<String> specializationIds = new HashSet<>();
        private int experienceYears;
        private String description;
        public Builder firstname(String value) { this.firstname = value; return this; }
        public Builder lastname(String value) { this.lastname = value; return this; }
        public Builder specializationIds(Set<String> value) { this.specializationIds = value; return this; }
        public Builder experienceYears(int value) { this.experienceYears = value; return this; }
        public Builder description(String value) { this.description = value; return this; }
        public CreateTrainerProfileRequest build() { return new CreateTrainerProfileRequest(firstname, lastname, specializationIds, experienceYears, description); }
    }
}
