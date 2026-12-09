package com.dev.quikkkk.modules.storage.dto;
import lombok.Builder;
import lombok.Getter;
import java.time.LocalDateTime;
@Getter @Builder
public class StoragePresignResponse {
 private String objectId;
 private String objectKey;
 private String uploadUrl;
 private String downloadUrl;
 private LocalDateTime expiresAt;
 private long maxUploadBytes;
}
