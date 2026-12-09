package com.dev.quikkkk.modules.storage.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;
@Entity @Table(name="student_files")
@Getter @Setter
public class StudentFile {
 @Id private String id;
 @Column(name="client_id",nullable=false) private String clientId;
 @Column(name="storage_object_id",nullable=false,unique=true) private String storageObjectId;
 @Column(nullable=false) private String category;
 private String title;
 private String description;
 @Column(name="created_date",nullable=false) private LocalDateTime createdDate;
 @Column(name="last_modified_date",nullable=false) private LocalDateTime lastModifiedDate;
 @Column(name="created_by") private String createdBy;
 @Column(name="last_modified_by") private String lastModifiedBy;
 @PrePersist void pre(){if(id==null)id=java.util.UUID.randomUUID().toString();if(createdDate==null)createdDate=LocalDateTime.now();if(lastModifiedDate==null)lastModifiedDate=createdDate;}
}
