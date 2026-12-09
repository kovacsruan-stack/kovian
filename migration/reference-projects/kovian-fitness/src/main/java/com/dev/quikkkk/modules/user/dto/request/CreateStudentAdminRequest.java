package com.dev.quikkkk.modules.user.dto.request;

import com.dev.quikkkk.modules.user.enums.ClientGender;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public class CreateStudentAdminRequest {
    @NotBlank private String firstname;
    @NotBlank private String lastname;
    @NotBlank @Email private String email;
    @NotBlank @Pattern(regexp = "^\\+?[0-9][0-9\\s()\\-]{8,18}$", message = "Informe um WhatsApp válido, por exemplo +351 917415300.") private String phone;
    @JsonFormat(pattern = "yyyy-MM-dd") private LocalDate birthdate;
    @NotNull private ClientGender gender;
    @NotNull private Boolean minor;
    @Pattern(regexp = "^(BR|PT|ES|FR|DE|IT|IE|NL|BE|AT|CH|GB)$", message = "Selecione um país válido.") private String countryCode;
    private String studentGroupId;
    private String guardianName;
    @Pattern(regexp = "^\\+?[0-9][0-9\\s()\\-]{8,18}$", message = "Informe um WhatsApp válido para o responsável.") private String guardianPhone;
    @JsonFormat(pattern = "yyyy-MM-dd") private LocalDate guardianBirthdate;

    public CreateStudentAdminRequest() { }

    public String getFirstname(){return firstname;} public void setFirstname(String v){firstname=v;}
    public String getLastname(){return lastname;} public void setLastname(String v){lastname=v;}
    public String getEmail(){return email;} public void setEmail(String v){email=v;}
    public String getPhone(){return phone;} public void setPhone(String v){phone=v;}
    public LocalDate getBirthdate(){return birthdate;} public void setBirthdate(LocalDate v){birthdate=v;}
    public ClientGender getGender(){return gender;} public void setGender(ClientGender v){gender=v;}
    public Boolean getMinor(){return minor;} public void setMinor(Boolean v){minor=v;}
    public String getCountryCode(){return countryCode;} public void setCountryCode(String v){countryCode=v;}
    public String getStudentGroupId(){return studentGroupId;} public void setStudentGroupId(String v){studentGroupId=v;}
    public String getGuardianName(){return guardianName;} public void setGuardianName(String v){guardianName=v;}
    public String getGuardianPhone(){return guardianPhone;} public void setGuardianPhone(String v){guardianPhone=v;}
    public LocalDate getGuardianBirthdate(){return guardianBirthdate;} public void setGuardianBirthdate(LocalDate v){guardianBirthdate=v;}
}
