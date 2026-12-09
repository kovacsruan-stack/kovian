package com.dev.quikkkk.modules.commercial.dto;

import jakarta.validation.constraints.*;

public record SalesPageDto(String id,String trainerId,String slug,String title,String subtitle,String description,boolean published,String contactUrl){
 public record Request(@NotBlank @Size(max=160) String slug,@NotBlank @Size(max=180) String title,@Size(max=500) String subtitle,@Size(max=20000) String description,boolean published,@Size(max=500) String contactUrl){}
}
