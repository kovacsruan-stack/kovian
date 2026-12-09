package com.dev.quikkkk.modules.storage.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
@Getter @Setter
public class StoragePresignRequest {
 @NotBlank @Size(max=40) private String objectType;
 @NotBlank @Size(max=255) private String filename;
 @NotBlank @Size(max=180) private String contentType;
 @Positive private long sizeBytes;
 @Size(max=50) private String entityType;
 @Size(max=36) private String entityId;
}
