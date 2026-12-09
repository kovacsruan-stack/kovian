package com.dev.quikkkk.modules.user.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.auth.entity.VerificationToken;
import com.dev.quikkkk.modules.notification.entity.Notification;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name="users",indexes={
        @Index(name="idx_user_email",columnList="user_email",unique=true),
        @Index(name="idx_user_enabled",columnList="user_enabled"),
        @Index(name="idx_user_created",columnList="created_date DESC"),
        @Index(name="idx_users_credential_version",columnList="id, credential_version")
})
public class User extends BaseEntity {
 @Column(name="user_email",nullable=false,unique=true) private String email;
 @Column(name="user_password",nullable=false) private String password;
 @Column(name="user_enabled",nullable=false) private boolean enabled;
 @Column(name="credential_version",nullable=false) private long credentialVersion;
 @Column(name="telegram_chat_id",unique=true) private String telegramChatId;
 @Column(name="contact_email",length=180) private String contactEmail;
 @Column(name="phone",length=30) private String phone;
 @Column(name="whatsapp",length=30) private String whatsapp;
 @Column(name="instagram",length=120) private String instagram;
 @Column(name="preferred_language",length=10) private String preferredLanguage;
 @Column(name="promotional_communication",nullable=false) private boolean promotionalCommunication;
 @JdbcTypeCode(SqlTypes.BINARY)
 @Column(name="profile_photo_data",columnDefinition="bytea") private byte[] profilePhotoData;
 @Column(name="profile_photo_content_type",length=80) private String profilePhotoContentType;
 @ManyToMany(fetch=FetchType.LAZY) @JoinTable(name="user_roles",joinColumns=@JoinColumn(name="user_id"),inverseJoinColumns=@JoinColumn(name="role_id"),indexes={@Index(name="idx_user_roles_user",columnList="user_id"),@Index(name="idx_user_roles_role",columnList="role_id")}) private Set<Role> roles=new HashSet<>();
 @OneToMany(mappedBy="user",fetch=FetchType.LAZY) private Set<VerificationToken> verificationTokens=new HashSet<>();
 @OneToOne(mappedBy="user",cascade=CascadeType.ALL) private ClientProfile clientProfile;
 @OneToOne(mappedBy="user",cascade=CascadeType.ALL) private TrainerProfile trainerProfile;
 @OneToMany(mappedBy="recipient",cascade=CascadeType.ALL) private Set<Notification> notification;

 public User(){super();}
 public User(String email,String password,boolean enabled,String telegramChatId,Set<Role> roles,Set<VerificationToken> verificationTokens,ClientProfile clientProfile,TrainerProfile trainerProfile,Set<Notification> notification){super();this.email=email;this.password=password;this.enabled=enabled;this.roles=roles==null?new HashSet<>():roles;this.verificationTokens=verificationTokens==null?new HashSet<>():verificationTokens;this.clientProfile=clientProfile;this.trainerProfile=trainerProfile;this.notification=notification;}
 public User(String id,LocalDateTime createdDate,LocalDateTime lastModifiedDate,String createdBy,String lastModifiedBy,String email,String password,boolean enabled,String telegramChatId,Set<Role> roles,Set<VerificationToken> verificationTokens,ClientProfile clientProfile,TrainerProfile trainerProfile,Set<Notification> notification){super(id,createdDate,lastModifiedDate,createdBy,lastModifiedBy);this.email=email;this.password=password;this.enabled=enabled;this.roles=roles==null?new HashSet<>():roles;this.verificationTokens=verificationTokens==null?new HashSet<>():verificationTokens;this.clientProfile=clientProfile;this.trainerProfile=trainerProfile;this.notification=notification;}

 public String getFirstname(){if(clientProfile!=null)return clientProfile.getFirstname();if(trainerProfile!=null)return trainerProfile.getFirstname();return "";} public String getLastname(){if(clientProfile!=null)return clientProfile.getLastname();if(trainerProfile!=null)return trainerProfile.getLastname();return "";}
 public String getEmail(){return email;} public void setEmail(String v){email=v;}
 public String getPassword(){return password;} public void setPassword(String v){password=v;}
 public boolean isEnabled(){return enabled;} public void setEnabled(boolean v){enabled=v;}
 public long getCredentialVersion(){return credentialVersion;}
 public void setCredentialVersion(long v){credentialVersion=v;}
 public void incrementCredentialVersion(){credentialVersion++;}
 public String getTelegramChatId(){return telegramChatId;} public void setTelegramChatId(String v){telegramChatId=v;}
 public String getContactEmail(){return contactEmail;} public void setContactEmail(String v){contactEmail=v;}
 public String getPhone(){return phone;} public void setPhone(String v){phone=v;}
 public String getWhatsapp(){return whatsapp;} public void setWhatsapp(String v){whatsapp=v;}
 public String getInstagram(){return instagram;} public void setInstagram(String v){instagram=v;}
 public String getPreferredLanguage(){return preferredLanguage;} public void setPreferredLanguage(String v){preferredLanguage=v;}
 public boolean isPromotionalCommunication(){return promotionalCommunication;} public void setPromotionalCommunication(boolean v){promotionalCommunication=v;}
 public byte[] getProfilePhotoData(){return profilePhotoData;} public void setProfilePhotoData(byte[] v){profilePhotoData=v;}
 public String getProfilePhotoContentType(){return profilePhotoContentType;} public void setProfilePhotoContentType(String v){profilePhotoContentType=v;}
 public Set<Role> getRoles(){return roles;} public void setRoles(Set<Role> v){roles=v;}
 public Set<VerificationToken> getVerificationTokens(){return verificationTokens;} public void setVerificationTokens(Set<VerificationToken> v){verificationTokens=v;}
 public ClientProfile getClientProfile(){return clientProfile;} public void setClientProfile(ClientProfile v){clientProfile=v;}
 public TrainerProfile getTrainerProfile(){return trainerProfile;} public void setTrainerProfile(TrainerProfile v){trainerProfile=v;}
 public Set<Notification> getNotification(){return notification;} public void setNotification(Set<Notification> v){notification=v;}

 public void clearPersonalData(){contactEmail=null;phone=null;whatsapp=null;instagram=null;preferredLanguage=null;promotionalCommunication=false;telegramChatId=null;profilePhotoData=null;profilePhotoContentType=null;if(getId()!=null) email="deleted+"+getId()+"@invalid.local";}

 public static Builder builder(){return new Builder();}
 public static class Builder {
  private String id; private LocalDateTime createdDate,lastModifiedDate; private String createdBy,lastModifiedBy,email,password,telegramChatId; private boolean enabled; private long credentialVersion; private Set<Role> roles=new HashSet<>(); private Set<VerificationToken> verificationTokens=new HashSet<>(); private ClientProfile clientProfile; private TrainerProfile trainerProfile; private Set<Notification> notification;
  public Builder id(String v){id=v;return this;} public Builder createdDate(LocalDateTime v){createdDate=v;return this;} public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;} public Builder createdBy(String v){createdBy=v;return this;} public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;} public Builder email(String v){email=v;return this;} public Builder password(String v){password=v;return this;} public Builder enabled(boolean v){enabled=v;return this;} public Builder credentialVersion(long v){credentialVersion=v;return this;} public Builder telegramChatId(String v){telegramChatId=v;return this;} public Builder roles(Set<Role> v){roles=v;return this;} public Builder verificationTokens(Set<VerificationToken> v){verificationTokens=v;return this;} public Builder clientProfile(ClientProfile v){clientProfile=v;return this;} public Builder trainerProfile(TrainerProfile v){trainerProfile=v;return this;} public Builder notification(Set<Notification> v){notification=v;return this;}
  public User build(){User u=new User(id,createdDate,lastModifiedDate,createdBy,lastModifiedBy,email,password,enabled,telegramChatId,roles,verificationTokens,clientProfile,trainerProfile,notification);u.setCredentialVersion(credentialVersion);return u;}
 }
}
