package com.dev.quikkkk.modules.storage.config;
import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration @RequiredArgsConstructor
public class ObjectStorageConfig {
 private final ObjectStorageProperties properties;
 @Bean
 public MinioClient minioClient(){
  String endpoint=properties.getEndpoint();
  if(endpoint==null||endpoint.isBlank()) endpoint="http://localhost:9000";
  String access=properties.getAccessKey().isBlank()?"disabled":properties.getAccessKey();
  String secret=properties.getSecretKey().isBlank()?"disabled":properties.getSecretKey();
  return MinioClient.builder().endpoint(endpoint).credentials(access,secret).build();
 }
}
