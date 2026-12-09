package com.dev.quikkkk.modules.progress.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.progress.enums.PhotoAngle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "progress_photos", indexes = @Index(name = "idx_photo_client_date", columnList = "client_id, photo_date DESC"))
public class ProgressPhoto extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "client_id", nullable = false) private ClientProfile client;
    @Column(name = "photo_date", nullable = false) private LocalDateTime photoDate;
    @Column(name = "photo_url", nullable = false) private String photoUrl;
    @Enumerated(EnumType.STRING) @Column(name = "angle") private PhotoAngle angle;
    @Column(name = "notes", columnDefinition = "TEXT") private String notes;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "measurement_id") private BodyMeasurement measurement;
    public ProgressPhoto(){super();}
    public ProgressPhoto(ClientProfile client,LocalDateTime photoDate,String photoUrl,PhotoAngle angle,String notes,BodyMeasurement measurement){super();this.client=client;this.photoDate=photoDate;this.photoUrl=photoUrl;this.angle=angle;this.notes=notes;this.measurement=measurement;}
    public ClientProfile getClient(){return client;}public void setClient(ClientProfile v){client=v;}public LocalDateTime getPhotoDate(){return photoDate;}public void setPhotoDate(LocalDateTime v){photoDate=v;}public String getPhotoUrl(){return photoUrl;}public void setPhotoUrl(String v){photoUrl=v;}public PhotoAngle getAngle(){return angle;}public void setAngle(PhotoAngle v){angle=v;}public String getNotes(){return notes;}public void setNotes(String v){notes=v;}public BodyMeasurement getMeasurement(){return measurement;}public void setMeasurement(BodyMeasurement v){measurement=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{private ClientProfile client;private LocalDateTime photoDate;private String photoUrl,notes;private PhotoAngle angle;private BodyMeasurement measurement;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;public Builder client(ClientProfile v){client=v;return this;}public Builder photoDate(LocalDateTime v){photoDate=v;return this;}public Builder photoUrl(String v){photoUrl=v;return this;}public Builder angle(PhotoAngle v){angle=v;return this;}public Builder notes(String v){notes=v;return this;}public Builder measurement(BodyMeasurement v){measurement=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}public ProgressPhoto build(){ProgressPhoto r=new ProgressPhoto(client,photoDate,photoUrl,angle,notes,measurement);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}}
}
