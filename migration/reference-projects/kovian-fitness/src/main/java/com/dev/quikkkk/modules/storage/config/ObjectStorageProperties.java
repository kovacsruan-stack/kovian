package com.dev.quikkkk.modules.storage.config;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
@Getter @Setter @Configuration @ConfigurationProperties(prefix="app.storage")
public class ObjectStorageProperties {
 private String provider="R2";
 private String endpoint="";
 private String region="auto";
 private String accessKey="";
 private String secretKey="";
 private String bucket="team-rk";
 private int presignedMinutes=15;
 private long maxUploadBytes=524288000L;
 private boolean autoCreateBucket=false;
}
