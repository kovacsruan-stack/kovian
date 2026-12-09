package com.dev.quikkkk.modules.storage.service.impl;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.BusinessUnitAccessPolicy;
import com.dev.quikkkk.modules.storage.config.ObjectStorageProperties;
import com.dev.quikkkk.modules.storage.dto.StoragePresignRequest;
import com.dev.quikkkk.modules.storage.dto.StoragePresignResponse;
import com.dev.quikkkk.modules.storage.entity.StorageObject;
import com.dev.quikkkk.modules.storage.repository.StorageObjectRepository;
import com.dev.quikkkk.modules.storage.service.ObjectStorageService;
import io.minio.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class ObjectStorageServiceImpl implements ObjectStorageService{
 private static final Set<String> TYPES=Set.of("EXERCISE_VIDEO","EXERCISE_IMAGE","STUDENT_PROFILE","STUDENT_ASSESSMENT","STUDENT_DOCUMENT","TRAINER_PROFILE","TRAINER_DOCUMENT","CONTENT_VIDEO","CONTENT_IMAGE","CONTENT_DOCUMENT","MESSAGE_ATTACHMENT","OTHER");
 private final StorageObjectRepository repository;
 private final MinioClient minio;
 private final ObjectStorageProperties properties;
 private final BusinessUnitAccessPolicy units;
 private final com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy clientAccessPolicy;
 private final com.dev.quikkkk.modules.user.utils.ClientProfileUtils clientProfileUtils;

 @Override @Transactional
 public StoragePresignResponse presignUpload(StoragePresignRequest request,UserPrincipal principal){
  String type=request.getObjectType().trim().toUpperCase(Locale.ROOT);
  validateType(type,request.getContentType());
  if(request.getSizeBytes()>properties.getMaxUploadBytes()) throw new IllegalArgumentException("Arquivo acima do limite permitido.");
  String unit=units.resolve(principal);
  validateStudentEntityAccess(type,request.getEntityType(),request.getEntityId(),principal);
  String id=UUID.randomUUID().toString();
  String filename=request.getFilename().replaceAll("[^A-Za-z0-9._-]","_");
  String key="units/"+unit+"/"+type.toLowerCase(Locale.ROOT)+"/"+id+"/"+filename;
  StorageObject object=new StorageObject();
  object.setId(id);object.setBusinessUnitId(unit);object.setOwnerUserId(principal.id());object.setEntityType(request.getEntityType());object.setEntityId(request.getEntityId());
  object.setObjectType(type);object.setObjectKey(key);object.setBucketName(properties.getBucket());object.setProvider(provider());
  object.setOriginalFilename(request.getFilename());object.setContentType(request.getContentType());object.setSizeBytes(request.getSizeBytes());object.setStatus("UPLOADING");
  object.setExpiresAt(LocalDateTime.now().plusMinutes(properties.getPresignedMinutes()));object.setCreatedBy(principal.id());object.setLastModifiedBy(principal.id());
  repository.save(object);
  try{
   ensureBucket();
   String upload=minio.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Method.PUT).bucket(properties.getBucket()).object(key).expiry(properties.getPresignedMinutes()*60).build());
   String download=minio.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Method.GET).bucket(properties.getBucket()).object(key).expiry(properties.getPresignedMinutes()*60).build());
   return StoragePresignResponse.builder().objectId(id).objectKey(key).uploadUrl(upload).downloadUrl(download).expiresAt(object.getExpiresAt()).maxUploadBytes(properties.getMaxUploadBytes()).build();
  }catch(Exception e){object.setStatus("FAILED");repository.save(object);throw new IllegalStateException("Não foi possível preparar o armazenamento.",e);}
 }
 @Override @Transactional
 public StorageObject completeUpload(String id,UserPrincipal principal){
  StorageObject object=findOwned(id,principal);
  if(!"UPLOADING".equals(object.getStatus()))return object;
  try{
   StatObjectResponse stat=minio.statObject(StatObjectArgs.builder().bucket(object.getBucketName()).object(object.getObjectKey()).build());
   if(stat.size()<=0||stat.size()>properties.getMaxUploadBytes())throw new IllegalArgumentException("Tamanho do objeto inválido.");
   if(!object.getContentType().equalsIgnoreCase(stat.contentType()))throw new IllegalArgumentException("Content-Type do objeto não corresponde ao solicitado.");
   object.setSizeBytes(stat.size());object.setStatus("READY");object.setCompletedDate(LocalDateTime.now());object.setLastModifiedBy(principal.id());object.setLastModifiedDate(LocalDateTime.now());
   return repository.save(object);
  }catch(Exception e){object.setStatus("FAILED");object.setLastModifiedDate(LocalDateTime.now());repository.save(object);throw new IllegalStateException("Upload não encontrado ou inválido.",e);}
 }
 @Override @Transactional(readOnly=true)
 public String presignDownload(String id,UserPrincipal principal){
  StorageObject object=findOwned(id,principal);
  if(!"READY".equals(object.getStatus()))throw new IllegalStateException("Arquivo ainda não está pronto.");
  try{return minio.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Method.GET).bucket(object.getBucketName()).object(object.getObjectKey()).expiry(properties.getPresignedMinutes()*60).build());}
  catch(Exception e){throw new IllegalStateException("Não foi possível gerar o acesso temporário.",e);}
 }
 @Override @Transactional
 public void delete(String id,UserPrincipal principal){
  StorageObject object=findOwned(id,principal);
  try{minio.removeObject(RemoveObjectArgs.builder().bucket(object.getBucketName()).object(object.getObjectKey()).build());}catch(Exception ignored){}
  object.setStatus("DELETED");object.setLastModifiedBy(principal.id());object.setLastModifiedDate(LocalDateTime.now());repository.save(object);
 }
 private StorageObject findOwned(String id,UserPrincipal p){
  StorageObject object=repository.findById(id).orElseThrow(()->new IllegalArgumentException("Arquivo não encontrado."));
  String unit=units.resolve(p);
  if(!unit.equals(object.getBusinessUnitId())&&!p.roles().contains("ADMIN"))throw new AccessDeniedException("Arquivo fora da unidade atual.");
  validateStudentEntityAccess(object.getObjectType(),object.getEntityType(),object.getEntityId(),p);
  return object;
 }
 private void validateStudentEntityAccess(String objectType,String entityType,String entityId,UserPrincipal principal){
  if(!objectType.startsWith("STUDENT_")) return;
  if(entityId==null||entityId.isBlank()||!"CLIENT".equalsIgnoreCase(entityType)) throw new AccessDeniedException("Arquivo de aluno exige vínculo CLIENT.");
  if(principal.roles().contains("ADMIN")) return;
  if(principal.roles().contains("CLIENT")){
   if(!clientProfileUtils.getCurrentClientProfile().getId().equals(entityId)) throw new AccessDeniedException("Arquivo de outro aluno.");
   return;
  }
  if(!clientAccessPolicy.hasAccess(principal,entityId)) throw new AccessDeniedException("Sem acesso operacional ao aluno.");
 }
 private void validateType(String type,String content){
  if(!TYPES.contains(type))throw new IllegalArgumentException("Tipo de arquivo não permitido.");
  String c=content.toLowerCase(Locale.ROOT);
  boolean video=type.endsWith("_VIDEO"), image=type.endsWith("_IMAGE")||type.equals("STUDENT_PROFILE")||type.equals("TRAINER_PROFILE");
  if(video&&!c.startsWith("video/"))throw new IllegalArgumentException("O tipo de conteúdo deve ser vídeo.");
  if(image&&!c.startsWith("image/"))throw new IllegalArgumentException("O tipo de conteúdo deve ser imagem.");
  if(type.endsWith("_DOCUMENT")&&!Set.of("application/pdf","image/jpeg","image/png","text/plain").contains(c))throw new IllegalArgumentException("Formato de documento não permitido.");
 }
 private String provider(){String p=properties.getProvider().trim().toUpperCase(Locale.ROOT);return Set.of("R2","S3","LOCAL").contains(p)?p:"R2";}
 private void ensureBucket()throws Exception{
  if(!properties.isAutoCreateBucket())return;
  if(!minio.bucketExists(BucketExistsArgs.builder().bucket(properties.getBucket()).build()))minio.makeBucket(MakeBucketArgs.builder().bucket(properties.getBucket()).build());
 }
}
