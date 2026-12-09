package com.dev.quikkkk.modules.storage.service;
import com.dev.quikkkk.modules.storage.entity.StorageObject;
import com.dev.quikkkk.modules.storage.repository.StorageObjectRepository;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
@Component @RequiredArgsConstructor
public class StorageCleanupScheduler {
 private final StorageObjectRepository repository;
 private final MinioClient minio;
  @Scheduled(fixedDelayString="${app.storage.cleanup-ms:3600000}")
 public void cleanupExpiredUploads(){
  LocalDateTime now=LocalDateTime.now();
  repository.findAll().stream().filter(o->"UPLOADING".equals(o.getStatus())&&o.getExpiresAt()!=null&&o.getExpiresAt().isBefore(now)).limit(100).forEach(this::expire);
 }
 private void expire(StorageObject o){
  try{minio.removeObject(RemoveObjectArgs.builder().bucket(o.getBucketName()).object(o.getObjectKey()).build());}catch(Exception ignored){}
  o.setStatus("FAILED");o.setLastModifiedDate(LocalDateTime.now());repository.save(o);
 }
}
