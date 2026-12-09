package com.dev.quikkkk.modules.user.dto.request;

import com.dev.quikkkk.modules.user.enums.ClientGender;
import com.dev.quikkkk.core.validation.ValidationPatterns;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public class UpdateClientProfileRequest {
    private String firstname;
    private String lastname;
    @Pattern(regexp = ValidationPatterns.PHONE_E164, message = "VALIDATION.CREATE.CLIENT.PROFILE.PHONE.INVALID")
    private String phone;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate birthdate;
    @Positive(message = "VALIDATION.UPDATE.CLIENT.PROFILE.HEIGHT.POSITIVE")
    private Double height;
    @Positive(message = "VALIDATION.UPDATE.CLIENT.PROFILE.WEIGHT.POSITIVE")
    private Double weight;
    @Positive(message = "VALIDATION.UPDATE.CLIENT.PROFILE.DAILY_WATER_TARGET.POSITIVE")
    private Integer dailyWaterTarget;
    @NotNull(message = "VALIDATION.CREATE.CLIENT.PROFILE.GENDER.NOT_NULL")
    private ClientGender gender;

    public UpdateClientProfileRequest() { }
    public UpdateClientProfileRequest(String firstname, String lastname, String phone, LocalDate birthdate, Double height, Double weight, Integer dailyWaterTarget, ClientGender gender) {
        this.firstname=firstname; this.lastname=lastname; this.phone=phone; this.birthdate=birthdate; this.height=height; this.weight=weight; this.dailyWaterTarget=dailyWaterTarget; this.gender=gender;
    }
    public String getFirstname(){return firstname;} public void setFirstname(String v){firstname=v;}
    public String getLastname(){return lastname;} public void setLastname(String v){lastname=v;}
    public String getPhone(){return phone;} public void setPhone(String v){phone=v;}
    public LocalDate getBirthdate(){return birthdate;} public void setBirthdate(LocalDate v){birthdate=v;}
    public Double getHeight(){return height;} public void setHeight(Double v){height=v;}
    public Double getWeight(){return weight;} public void setWeight(Double v){weight=v;}
    public Integer getDailyWaterTarget(){return dailyWaterTarget;} public void setDailyWaterTarget(Integer v){dailyWaterTarget=v;}
    public ClientGender getGender(){return gender;} public void setGender(ClientGender v){gender=v;}

    public static Builder builder(){return new Builder();}
    public static class Builder {
        private String firstname,lastname,phone; private LocalDate birthdate; private Double height,weight; private Integer dailyWaterTarget; private ClientGender gender;
        public Builder firstname(String v){firstname=v;return this;} public Builder lastname(String v){lastname=v;return this;} public Builder phone(String v){phone=v;return this;} public Builder birthdate(LocalDate v){birthdate=v;return this;} public Builder height(Double v){height=v;return this;} public Builder weight(Double v){weight=v;return this;} public Builder dailyWaterTarget(Integer v){dailyWaterTarget=v;return this;} public Builder gender(ClientGender v){gender=v;return this;}
        public UpdateClientProfileRequest build(){return new UpdateClientProfileRequest(firstname,lastname,phone,birthdate,height,weight,dailyWaterTarget,gender);}
    }
}
