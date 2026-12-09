package com.dev.quikkkk.modules.storage.health;

import com.dev.quikkkk.modules.storage.config.ObjectStorageProperties;
import io.minio.MinioClient;
import io.minio.BucketExistsArgs;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("objectStorage")
public class ObjectStorageHealthIndicator implements HealthIndicator {
 private final MinioClient client;
 private final ObjectStorageProperties properties;

 public ObjectStorageHealthIndicator(MinioClient client,ObjectStorageProperties properties){
  this.client=client;
  this.properties=properties;
 }

 @Override
 public Health health(){
  if(properties.getEndpoint()==null || properties.getEndpoint().isBlank()
    || properties.getAccessKey()==null || properties.getAccessKey().isBlank()
    || properties.getSecretKey()==null || properties.getSecretKey().isBlank()){
   return Health.unknown()
    .withDetail("provider",properties.getProvider())
    .withDetail("bucket",properties.getBucket())
    .withDetail("configured",false)
    .withDetail("reason","Storage credentials or endpoint are not configured")
    .build();
  }

  try{
   boolean exists=client.bucketExists(
    BucketExistsArgs.builder().bucket(properties.getBucket()).build());
   if(!exists){
    return Health.down()
     .withDetail("provider",properties.getProvider())
     .withDetail("bucket",properties.getBucket())
     .withDetail("configured",true)
     .withDetail("bucketExists",false)
     .build();
   }
   return Health.up()
    .withDetail("provider",properties.getProvider())
    .withDetail("bucket",properties.getBucket())
    .withDetail("configured",true)
    .withDetail("bucketExists",true)
    .build();
  }catch(Exception e){
   return Health.down()
    .withDetail("provider",properties.getProvider())
    .withDetail("bucket",properties.getBucket())
    .withDetail("configured",true)
    .withException(e)
    .build();
  }
 }
}
