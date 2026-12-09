package com.dev.quikkkk.modules.storage.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
@Entity @Table(name="exercise_media")
@Getter @Setter
public class ExerciseMedia {
 @Id private String id;
 @Column(name="exercise_id",nullable=false) private String exerciseId;
 @Column(name="storage_object_id",nullable=false,unique=true) private String storageObjectId;
 @Column(name="media_type",nullable=false) private String mediaType;
 private String title;
 @Column(name="sort_order",nullable=false) private int sortOrder;
 @Column(name="is_primary",nullable=false) private boolean primary;
 @Column(name="created_date",nullable=false) private LocalDateTime createdDate;
 @Column(name="last_modified_date",nullable=false) private LocalDateTime lastModifiedDate;
 @Column(name="created_by") private String createdBy;
 @Column(name="last_modified_by") private String lastModifiedBy;
 @PrePersist void pre(){if(id==null)id=java.util.UUID.randomUUID().toString();if(createdDate==null)createdDate=LocalDateTime.now();if(lastModifiedDate==null)lastModifiedDate=createdDate;}
}
