package com.dev.quikkkk.modules.storage.dto;
import com.dev.quikkkk.modules.storage.entity.StorageObject;
import lombok.Builder;
import lombok.Getter;
import java.time.LocalDateTime;
@Getter @Builder
public class StorageObjectResponse {
 private String id; private String objectType; private String entityType; private String entityId; private String originalFilename; private String contentType; private Long sizeBytes; private String status; private LocalDateTime createdDate; private LocalDateTime completedDate;
 public static StorageObjectResponse from(StorageObject o){return builder().id(o.getId()).objectType(o.getObjectType()).entityType(o.getEntityType()).entityId(o.getEntityId()).originalFilename(o.getOriginalFilename()).contentType(o.getContentType()).sizeBytes(o.getSizeBytes()).status(o.getStatus()).createdDate(o.getCreatedDate()).completedDate(o.getCompletedDate()).build();}
}
