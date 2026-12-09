package com.dev.quikkkk.modules.storage.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
@Getter @Setter
public class StudentFileCreateRequest {
 @NotBlank @Size(max=36) private String storageObjectId;
 @NotBlank @Size(max=40) private String category;
 @Size(max=180) private String title;
 @Size(max=500) private String description;
}
