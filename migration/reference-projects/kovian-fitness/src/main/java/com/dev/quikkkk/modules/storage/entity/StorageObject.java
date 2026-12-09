package com.dev.quikkkk.modules.storage.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
@Entity @Table(name="storage_objects")
@Getter @Setter
public class StorageObject {
 @Id private String id;
 @Column(name="business_unit_id") private String businessUnitId;
 @Column(name="owner_user_id") private String ownerUserId;
 @Column(name="entity_type") private String entityType;
 @Column(name="entity_id") private String entityId;
 @Column(name="object_type",nullable=false) private String objectType;
 @Column(name="object_key",nullable=false,unique=true,length=700) private String objectKey;
 @Column(name="bucket_name",nullable=false) private String bucketName;
 @Column(name="provider",nullable=false) private String provider;
 @Column(name="original_filename") private String originalFilename;
 @Column(name="content_type",nullable=false) private String contentType;
 @Column(name="size_bytes") private Long sizeBytes;
 @Column(name="checksum_sha256") private String checksumSha256;
 @Column(name="status",nullable=false) private String status;
 @Column(name="created_date",nullable=false) private LocalDateTime createdDate;
 @Column(name="last_modified_date",nullable=false) private LocalDateTime lastModifiedDate;
 @Column(name="completed_date") private LocalDateTime completedDate;
 @Column(name="expires_at") private LocalDateTime expiresAt;
 @Column(name="created_by") private String createdBy;
 @Column(name="last_modified_by") private String lastModifiedBy;
 @PrePersist void prePersist(){if(id==null)id=java.util.UUID.randomUUID().toString();if(createdDate==null)createdDate=LocalDateTime.now();if(lastModifiedDate==null)lastModifiedDate=createdDate;}
}
