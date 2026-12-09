package com.dev.quikkkk.modules.storage.service;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.storage.dto.StoragePresignRequest;
import com.dev.quikkkk.modules.storage.dto.StoragePresignResponse;
import com.dev.quikkkk.modules.storage.entity.StorageObject;
public interface ObjectStorageService{
 StoragePresignResponse presignUpload(StoragePresignRequest request,UserPrincipal principal);
 StorageObject completeUpload(String objectId,UserPrincipal principal);
 String presignDownload(String objectId,UserPrincipal principal);
 void delete(String objectId,UserPrincipal principal);
}
