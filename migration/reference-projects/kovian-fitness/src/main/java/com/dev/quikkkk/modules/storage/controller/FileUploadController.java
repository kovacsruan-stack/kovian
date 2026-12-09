package com.dev.quikkkk.modules.storage.controller;

import com.dev.quikkkk.modules.storage.service.IFileUploadService;
import com.dev.quikkkk.modules.expansion.service.BrandEntitlementService;
import com.dev.quikkkk.core.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/storage")
@RequiredArgsConstructor
public class FileUploadController {
 private final IFileUploadService service;
 private final BrandEntitlementService brandEntitlements;
 @PostMapping(value="/images",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public Map<String,String> uploadImage(@RequestPart("file") MultipartFile file,@RequestParam(value="purpose",required=false) String purpose,@AuthenticationPrincipal UserPrincipal principal){
  if(purpose!=null){
   String capability=switch(purpose.trim().toUpperCase(java.util.Locale.ROOT)){case "BRAND_LOGO" -> "canCustomizeLogo";case "BRAND_ICON" -> "canCustomizeIcon";case "BRAND_COVER" -> "canCustomizeCover";default -> null;};
   if(capability!=null && !brandEntitlements.allows(principal,capability)) throw new IllegalStateException("Seu plano não permite personalizar este recurso de marca.");
  }
  String id=service.storeImageFile(file);return Map.of("id",id,"url","/api/v1/storage/images/"+id);
 }
 @GetMapping("/images/{id}")
 public org.springframework.http.ResponseEntity<org.springframework.core.io.Resource> image(@PathVariable String id,@RequestHeader(value="Range",required=false) String range){return service.serveImage(id,range);}
}