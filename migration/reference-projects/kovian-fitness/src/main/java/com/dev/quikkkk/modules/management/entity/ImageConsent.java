package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="image_consents", indexes={@Index(name="idx_image_consent_user",columnList="user_id"),@Index(name="idx_image_consent_user_date",columnList="user_id,accepted_at")})
public class ImageConsent extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
    @Column(name="authorized",nullable=false) private boolean authorized;
    @Column(name="scope",nullable=false,length=40) private String scope;
    @Column(name="version",nullable=false,length=40) private String version;
    @Column(name="accepted_at",nullable=false) private LocalDateTime acceptedAt;
    public ImageConsent(){super();}
    public User getUser(){return user;} public void setUser(User v){user=v;}
    public boolean isAuthorized(){return authorized;} public void setAuthorized(boolean v){authorized=v;}
    public String getScope(){return scope;} public void setScope(String v){scope=v;}
    public String getVersion(){return version;} public void setVersion(String v){version=v;}
    public LocalDateTime getAcceptedAt(){return acceptedAt;} public void setAcceptedAt(LocalDateTime v){acceptedAt=v;}
}
