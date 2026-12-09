package com.dev.quikkkk.modules.user.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class UpdateAccountProfileRequest {
    @Size(max = 160) private String firstname;
    @Size(max = 160) private String lastname;
    @Size(max = 30) @Pattern(regexp = "^$|^\\+?[0-9]{10,15}$") private String phone;
    @Size(max = 30) @Pattern(regexp = "^$|^\\+?[0-9]{10,15}$") private String whatsapp;
    @Email @Size(max = 180) private String contactEmail;
    @Size(max = 120) private String instagram;
    @Size(max = 10) private String preferredLanguage;
    private boolean promotionalCommunication;
    @Size(max = 40) private String cref;
    @Pattern(regexp = "^$|^[A-Za-z]{2}$") @Size(max = 2) private String crefState;
    @Size(max = 255) private String professionalBio;
    @Size(max = 120) private String professionalCity;

    public String getFirstname(){return firstname;} public void setFirstname(String v){firstname=v;}
    public String getLastname(){return lastname;} public void setLastname(String v){lastname=v;}
    public String getPhone(){return phone;} public void setPhone(String v){phone=v;}
    public String getWhatsapp(){return whatsapp;} public void setWhatsapp(String v){whatsapp=v;}
    public String getContactEmail(){return contactEmail;} public void setContactEmail(String v){contactEmail=v;}
    public String getInstagram(){return instagram;} public void setInstagram(String v){instagram=v;}
    public String getPreferredLanguage(){return preferredLanguage;} public void setPreferredLanguage(String v){preferredLanguage=v;}
    public boolean isPromotionalCommunication(){return promotionalCommunication;} public void setPromotionalCommunication(boolean v){promotionalCommunication=v;}
    public String getCref(){return cref;} public void setCref(String v){cref=v;}
    public String getCrefState(){return crefState;} public void setCrefState(String v){crefState=v;}
    public String getProfessionalBio(){return professionalBio;} public void setProfessionalBio(String v){professionalBio=v;}
    public String getProfessionalCity(){return professionalCity;} public void setProfessionalCity(String v){professionalCity=v;}
}