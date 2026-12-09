package com.dev.quikkkk.modules.user.dto.request;

import jakarta.validation.constraints.Positive;
import java.util.Set;

public class UpdateTrainerProfileRequest {
 private String firstname,lastname,description,cref,crefState,professionalBio,professionalCity,profilePhotoUrl,coverPhotoUrl,publicHeadline,publicCtaLabel,publicCtaUrl;
 private Set<String> specializationIds;
 @Positive(message="VALIDATION.CREATE.TRAINER.PROFILE.EXPERIENCE.YEARS.MUST.BE.POSITIVE") private Integer experienceYears;
 public UpdateTrainerProfileRequest(){}
 public UpdateTrainerProfileRequest(String firstname,String lastname,Set<String> specializationIds,Integer experienceYears,String description,String cref,String crefState,String professionalBio,String professionalCity){
  this.firstname=firstname;this.lastname=lastname;this.specializationIds=specializationIds;this.experienceYears=experienceYears;this.description=description;this.cref=cref;this.crefState=crefState;this.professionalBio=professionalBio;this.professionalCity=professionalCity;
 }
 public String getFirstname(){return firstname;} public void setFirstname(String v){firstname=v;}
 public String getLastname(){return lastname;} public void setLastname(String v){lastname=v;}
 public Set<String> getSpecializationIds(){return specializationIds;} public void setSpecializationIds(Set<String> v){specializationIds=v;}
 public Integer getExperienceYears(){return experienceYears;} public void setExperienceYears(Integer v){experienceYears=v;}
 public String getDescription(){return description;} public void setDescription(String v){description=v;}
 public String getCref(){return cref;} public void setCref(String v){cref=v;}
 public String getCrefState(){return crefState;} public void setCrefState(String v){crefState=v;}
 public String getProfessionalBio(){return professionalBio;} public void setProfessionalBio(String v){professionalBio=v;}
 public String getProfessionalCity(){return professionalCity;} public void setProfessionalCity(String v){professionalCity=v;} public String getProfilePhotoUrl(){return profilePhotoUrl;} public void setProfilePhotoUrl(String v){profilePhotoUrl=v;} public String getCoverPhotoUrl(){return coverPhotoUrl;} public void setCoverPhotoUrl(String v){coverPhotoUrl=v;} public String getPublicHeadline(){return publicHeadline;} public void setPublicHeadline(String v){publicHeadline=v;} public String getPublicCtaLabel(){return publicCtaLabel;} public void setPublicCtaLabel(String v){publicCtaLabel=v;} public String getPublicCtaUrl(){return publicCtaUrl;} public void setPublicCtaUrl(String v){publicCtaUrl=v;}
 public static Builder builder(){return new Builder();}
 public static class Builder {
  private String firstname,lastname,description,cref,crefState,professionalBio,professionalCity,profilePhotoUrl,coverPhotoUrl,publicHeadline,publicCtaLabel,publicCtaUrl; private Set<String> specializationIds; private Integer experienceYears;
  public Builder firstname(String v){firstname=v;return this;} public Builder lastname(String v){lastname=v;return this;} public Builder specializationIds(Set<String> v){specializationIds=v;return this;} public Builder experienceYears(Integer v){experienceYears=v;return this;} public Builder description(String v){description=v;return this;} public Builder cref(String v){cref=v;return this;} public Builder crefState(String v){crefState=v;return this;} public Builder professionalBio(String v){professionalBio=v;return this;} public Builder professionalCity(String v){professionalCity=v;return this;}
  public UpdateTrainerProfileRequest build(){return new UpdateTrainerProfileRequest(firstname,lastname,specializationIds,experienceYears,description,cref,crefState,professionalBio,professionalCity);}
 }
}