package com.dev.quikkkk.modules.ai.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class KoviDomainIdentitySigner {
    private final byte[] secret; private final long ttlSeconds;
    public KoviDomainIdentitySigner(String secret,long ttlSeconds){
        if(secret==null||secret.length()<32) throw new IllegalArgumentException("KOVI domain federation secret must contain at least 32 characters.");
        this.secret=secret.getBytes(StandardCharsets.UTF_8); this.ttlSeconds=Math.max(10,Math.min(ttlSeconds,300));
    }
    public KoviDomainIdentityVerifier.Identity issue(String workspaceId,String userId){
        if(workspaceId==null||userId==null||workspaceId.isBlank()||userId.isBlank()) throw new IllegalArgumentException("workspaceId and userId are required.");
        String issued=Instant.now().toString(), expires=Instant.now().plusSeconds(ttlSeconds).toString(), nonce=UUID.randomUUID().toString();
        List<String> permissions=List.of("fitness.read").stream().sorted().toList(), tools=List.of("fitness.get_student_context","fitness.get_action_catalog").stream().sorted().toList();
        String canonical="{\"service\":\"kovian-fitness\",\"domain\":\"fitness\",\"workspaceId\":\""+esc(workspaceId)+"\",\"userId\":\""+esc(userId)+"\",\"permissions\":[\"fitness.read\"],\"allowedTools\":[\"fitness.get_action_catalog\",\"fitness.get_student_context\"],\"issuedAt\":\""+issued+"\",\"expiresAt\":\""+expires+"\",\"nonce\":\""+nonce+"\"}";
        return new KoviDomainIdentityVerifier.Identity("kovian-fitness","fitness",workspaceId,userId,permissions,tools,issued,expires,nonce,sign(canonical));
    }
    private String sign(String value){
        try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret,"HmacSHA256"));byte[] d=mac.doFinal(value.getBytes(StandardCharsets.UTF_8));StringBuilder s=new StringBuilder();for(byte b:d)s.append(String.format("%02x",b));return s.toString();}
        catch(Exception e){throw new IllegalStateException(e);}
    }
    private String esc(String v){return v==null?"":v.replace("\\","\\\\").replace("\"","\\\"");}
}