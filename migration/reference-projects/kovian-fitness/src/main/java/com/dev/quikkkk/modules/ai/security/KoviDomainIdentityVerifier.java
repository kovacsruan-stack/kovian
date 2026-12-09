package com.dev.quikkkk.modules.ai.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import javax.crypto.Mac;import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.time.Duration;import java.time.Instant;import java.util.*;import java.util.concurrent.ConcurrentHashMap;

public final class KoviDomainIdentityVerifier {
 private final byte[] secret;
 private final StringRedisTemplate redis;
 private final ConcurrentHashMap<String,Instant> localSeenNonces=new ConcurrentHashMap<>();
 public KoviDomainIdentityVerifier(String secret){this(secret,null);}
 public KoviDomainIdentityVerifier(String secret,StringRedisTemplate redis){if(secret==null||secret.length()<32)throw new IllegalArgumentException("KOVI domain federation secret must contain at least 32 characters.");this.secret=secret.getBytes(StandardCharsets.UTF_8);this.redis=redis;}
 public boolean verify(Identity i){
  try{
   if(i==null||i.service()==null||!i.service().equals("kovian-fitness")||i.domain()==null||!i.domain().equals("fitness")||i.workspaceId()==null||i.userId()==null||i.nonce()==null||i.nonce().length()<16||i.nonce().length()>128||i.signature()==null||!i.signature().matches("^[a-fA-F0-9]{64}$"))return false;
   Instant issued=Instant.parse(i.issuedAt()),expires=Instant.parse(i.expiresAt()),now=Instant.now();
   if(!expires.isAfter(now)||issued.isAfter(now.plusSeconds(5))||expires.isAfter(issued.plusSeconds(300)))return false;
   String expected=signature(i);
   if(!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),i.signature().getBytes(StandardCharsets.UTF_8)))return false;
   return reserveNonce(i.nonce(),expires,now);
  }catch(RuntimeException e){return false;}
 }
 private boolean reserveNonce(String nonce,Instant expires,Instant now){
  Duration ttl=Duration.between(now,expires); if(ttl.isNegative()||ttl.isZero())return false;
  if(redis!=null){String nonceKey=hash(nonce);Boolean accepted=redis.opsForValue().setIfAbsent("kovi:federation:nonce:"+nonceKey,"1",ttl);return Boolean.TRUE.equals(accepted);}
  localSeenNonces.entrySet().removeIf(e->e.getValue().isBefore(now));
  if(localSeenNonces.size()>10000)return false;
  return localSeenNonces.putIfAbsent(nonce,expires)==null;
 }
 private String hash(String value){try{var md=MessageDigest.getInstance("SHA-256");var bytes=md.digest(value.getBytes(StandardCharsets.UTF_8));var out=new StringBuilder(64);for(byte b:bytes)out.append(String.format("%02x",b));return out.toString();}catch(Exception e){throw new IllegalStateException(e);}}
 private String signature(Identity i){try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret,"HmacSHA256"));String canonical="{\"service\":\""+esc(i.service())+"\",\"domain\":\""+esc(i.domain())+"\",\"workspaceId\":\""+esc(i.workspaceId())+"\",\"userId\":\""+esc(i.userId())+"\",\"permissions\":"+strings(i.permissions())+",\"allowedTools\":"+strings(i.allowedTools())+",\"issuedAt\":\""+esc(i.issuedAt())+"\",\"expiresAt\":\""+esc(i.expiresAt())+"\",\"nonce\":\""+esc(i.nonce())+"\"}";byte[] d=mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8));StringBuilder out=new StringBuilder();for(byte b:d)out.append(String.format("%02x",b));return out.toString();}catch(Exception e){throw new IllegalStateException(e);}}
 private String strings(List<String> v){return v==null?"[]":"["+v.stream().sorted().map(x->"\""+esc(x)+"\"").reduce((a,b)->a+","+b).orElse("")+"]";}
 private String esc(String v){return v==null?"":v.replace("\\","\\\\").replace("\"","\\\"");}
 public record Identity(String service,String domain,String workspaceId,String userId,List<String> permissions,List<String> allowedTools,String issuedAt,String expiresAt,String nonce,String signature){}
}