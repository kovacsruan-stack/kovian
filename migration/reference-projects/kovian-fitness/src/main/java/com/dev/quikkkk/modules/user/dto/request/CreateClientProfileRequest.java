package com.dev.quikkkk.modules.user.dto.request;

import com.dev.quikkkk.modules.user.enums.ClientGender;
import com.dev.quikkkk.core.validation.ValidationPatterns;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public class CreateClientProfileRequest {
    @NotBlank(message = "VALIDATION.CREATE.CLIENT.PROFILE.FIRST.NAME.NOT_BLANK")
    private String firstname;

    @NotBlank(message = "VALIDATION.CREATE.CLIENT.PROFILE.LAST.NAME.NOT_BLANK")
    private String lastname;

    @NotBlank(message = "VALIDATION.CREATE.CLIENT.PROFILE.PHONE.NOT_BLANK")
    @Pattern(regexp = ValidationPatterns.PHONE_E164, message = "VALIDATION.CREATE.CLIENT.PROFILE.PHONE.INVALID")
    private String phone;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate birthdate;

    @Positive(message = "VALIDATION.CREATE.CLIENT.PROFILE.HEIGHT.POSITIVE")
    private Double height;

    @Positive(message = "VALIDATION.CREATE.CLIENT.PROFILE.WEIGHT.POSITIVE")
    private Double weight;

    @Positive(message = "VALIDATION.CREATE.CLIENT.PROFILE.DAILY_WATER_TARGET.POSITIVE")
    private Integer dailyWaterTarget;

    @NotNull(message = "VALIDATION.CREATE.CLIENT.PROFILE.GENDER.NOT_NULL")
    private ClientGender gender;

    public CreateClientProfileRequest() { }

    public CreateClientProfileRequest(String firstname, String lastname, String phone, LocalDate birthdate, Double height, Double weight, Integer dailyWaterTarget, ClientGender gender) {
        this.firstname = firstname; this.lastname = lastname; this.phone = phone; this.birthdate = birthdate; this.height = height; this.weight = weight; this.dailyWaterTarget = dailyWaterTarget; this.gender = gender;
    }

    public String getFirstname() { return firstname; }
    public void setFirstname(String firstname) { this.firstname = firstname; }
    public String getLastname() { return lastname; }
    public void setLastname(String lastname) { this.lastname = lastname; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public LocalDate getBirthdate() { return birthdate; }
    public void setBirthdate(LocalDate birthdate) { this.birthdate = birthdate; }
    public Double getHeight() { return height; }
    public void setHeight(Double height) { this.height = height; }
    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }
    public Integer getDailyWaterTarget() { return dailyWaterTarget; }
    public void setDailyWaterTarget(Integer dailyWaterTarget) { this.dailyWaterTarget = dailyWaterTarget; }
    public ClientGender getGender() { return gender; }
    public void setGender(ClientGender gender) { this.gender = gender; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private String firstname, lastname, phone; private LocalDate birthdate; private Double height, weight; private Integer dailyWaterTarget; private ClientGender gender;
        public Builder firstname(String v) { this.firstname = v; return this; }
        public Builder lastname(String v) { this.lastname = v; return this; }
        public Builder phone(String v) { this.phone = v; return this; }
        public Builder birthdate(LocalDate v) { this.birthdate = v; return this; }
        public Builder height(Double v) { this.height = v; return this; }
        public Builder weight(Double v) { this.weight = v; return this; }
        public Builder dailyWaterTarget(Integer v) { this.dailyWaterTarget = v; return this; }
        public Builder gender(ClientGender v) { this.gender = v; return this; }
        public CreateClientProfileRequest build() { return new CreateClientProfileRequest(firstname, lastname, phone, birthdate, height, weight, dailyWaterTarget, gender); }
    }
}
