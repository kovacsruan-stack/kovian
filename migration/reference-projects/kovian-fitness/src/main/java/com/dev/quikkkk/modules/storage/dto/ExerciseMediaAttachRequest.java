package com.dev.quikkkk.modules.storage.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
@Getter @Setter
public class ExerciseMediaAttachRequest{
 @NotBlank @Size(max=36) private String storageObjectId;
 @NotBlank @Size(max=20) private String mediaType;
 @Size(max=180) private String title;
 private int sortOrder;
 private boolean primary;
}
