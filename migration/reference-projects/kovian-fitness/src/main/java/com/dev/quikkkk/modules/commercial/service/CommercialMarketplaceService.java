package com.dev.quikkkk.modules.commercial.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CommercialMarketplaceService {
    private final NamedParameterJdbcTemplate jdbc;
    private final TrainerClientAccessPolicy accessPolicy;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient=HttpClient.newHttpClient();
    @Value("${MERCADOPAGO_ACCESS_TOKEN:}") private String mercadoPagoToken;
    @Value("${MERCADOPAGO_WEBHOOK_SECRET:}") private String mercadoPagoWebhookSecret;
    @Value("${MERCADOPAGO_NOTIFICATION_URL:}") private String mercadoPagoNotificationUrl;
    @Value("${FRONTEND_PUBLIC_URL:}") private String frontendUrl;

    @Transactional(readOnly = true)
    public Map<String,Object> publicProfile(String slug) {
        Map<String,Object> profile = jdbc.queryForMap("""
            SELECT id,trainer_id trainerId,slug,headline,bio,specialties,professional_city professionalCity,
                   profile_photo_url profilePhotoUrl,cover_photo_url coverPhotoUrl,logo_url logoUrl,
                   primary_color primaryColor,secondary_color secondaryColor,published
            FROM public_trainer_profiles WHERE lower(slug)=lower(:slug) AND published=true
            """, Map.of("slug", slug));
        String trainerId=String.valueOf(profile.get("trainerId"));
        List<Map<String,Object>> services=jdbc.queryForList("""
            SELECT id,name,slug,description,modality,location,price,currency,billing_period billingPeriod,
                   capacity,availability_json availability,active
            FROM commercial_services WHERE trainer_id=:trainer AND active=true ORDER BY name
            """,Map.of("trainer",trainerId));
        return Map.of("profile",profile,"services",services);
    }

    @Transactional
    public Map<String,Object> createService(UserPrincipal principal, Map<String,Object> request) {
        String trainerId=trainerId(principal);
        String name=requireText(request,"name");
        String slug=slug(request.get("slug")==null?name:String.valueOf(request.get("slug")));
        BigDecimal price=decimal(request.get("price"));
        if(price==null || price.signum()<0) throw new IllegalArgumentException("Invalid price");
        String modality=enumValue(request.get("modality"),"ONLINE");
        if(!List.of("ONLINE","IN_PERSON","HYBRID").contains(modality)) throw new IllegalArgumentException("Invalid modality");
        String id=UUID.randomUUID().toString();
        jdbc.update("""
            INSERT INTO commercial_services(id,trainer_id,name,slug,description,modality,location,price,currency,billing_period,capacity,availability_json)
            VALUES(:id,:trainer,:name,:slug,:description,:modality,:location,:price,:currency,:period,:capacity,CAST(:availability AS jsonb))
            """,new MapSqlParameterSource()
                .addValue("id",id).addValue("trainer",trainerId).addValue("name",name).addValue("slug",slug)
                .addValue("description",text(request,"description")).addValue("modality",modality)
                .addValue("location",text(request,"location")).addValue("price",price)
                .addValue("currency",textOr(request,"currency","BRL")).addValue("period",textOr(request,"billingPeriod","MONTHLY"))
                .addValue("capacity",integer(request,"capacity")).addValue("availability",json(request.get("availability"))));
        return jdbc.queryForMap("SELECT * FROM commercial_services WHERE id=:id",Map.of("id",id));
    }

    @Transactional
    public Map<String,Object> captureLead(String slug, Map<String,Object> request, String source) {
        Map<String,Object> profile=jdbc.queryForMap("SELECT trainer_id trainerId FROM public_trainer_profiles WHERE lower(slug)=lower(:slug) AND published=true",Map.of("slug",slug));
        String trainerId=String.valueOf(profile.get("trainerId"));
        String name=requireText(request,"name"),email=requireText(request,"email");
        String leadId=UUID.randomUUID().toString();
        jdbc.update("""
            INSERT INTO growth_leads(id,trainer_id,name,email,phone,message,source,stage,created_date)
            VALUES(:id,:trainer,:name,:email,:phone,:message,:source,
        COALESCE((SELECT name FROM sales_funnel_stages WHERE trainer_id=:trainer AND active=true ORDER BY position,id LIMIT 1),'NEW'),
        CURRENT_TIMESTAMP)
            """,new MapSqlParameterSource().addValue("id",leadId).addValue("trainer",trainerId).addValue("name",name)
                .addValue("email",email).addValue("phone",text(request,"phone")).addValue("message",text(request,"message")).addValue("source",textOr(request,"source",source)));
        event(trainerId,"LEAD_CAPTURED",source,leadId,null,null);
        return Map.of("id",leadId,"status","NEW");
    }

    @Transactional(readOnly = true)
    public List<Map<String,Object>> services(UserPrincipal principal) {
        String trainerId=trainerId(principal);
        return jdbc.queryForList("""
            SELECT id,name,slug,description,modality,location,price,currency,billing_period billingPeriod,
                   capacity,availability_json availability,active
            FROM commercial_services WHERE trainer_id=:trainer ORDER BY created_date DESC
            """,Map.of("trainer",trainerId));
    }

    @Transactional(readOnly = true)
    public List<Map<String,Object>> pipeline(UserPrincipal principal) {
        String trainerId=trainerId(principal);
        return jdbc.queryForList("""
            SELECT id,name,email,phone,source,status,message,notes,created_date createdDate
            FROM growth_leads WHERE trainer_id=:trainer ORDER BY created_date DESC
            """,Map.of("trainer",trainerId));
    }

    @Transactional
    public Map<String,Object> moveLead(UserPrincipal principal,String leadId,String stage) {
        String trainerId=trainerId(principal);
        if(!List.of("NEW","CONTACTED","QUALIFIED","PROPOSAL","WON","LOST").contains(stage)) throw new IllegalArgumentException("Invalid stage");
        int n=jdbc.update("UPDATE growth_leads SET status=:status WHERE id=:id AND trainer_id=:trainer",Map.of("status",stage,"id",leadId,"trainer",trainerId));
        if(n==0) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        event(trainerId,"LEAD_STAGE_CHANGED",stage,leadId,null,null);
        return Map.of("leadId",leadId,"stage",stage);
    }

    @Transactional
    public Map<String,Object> createCoupon(UserPrincipal principal,Map<String,Object> request) {
        String trainerId=trainerId(principal), code=requireText(request,"code").toUpperCase();
        String type=enumValue(request.get("discountType"),"PERCENT");
        BigDecimal value=decimal(request.get("discountValue"));
        if(value==null || value.signum()<0 || ("PERCENT".equals(type)&&value.compareTo(BigDecimal.valueOf(100))>0)) throw new IllegalArgumentException("Invalid discount");
        String id=UUID.randomUUID().toString();
        jdbc.update("""
            INSERT INTO commercial_coupons(id,trainer_id,code,discount_type,discount_value,max_uses,valid_from,valid_until)
            VALUES(:id,:trainer,:code,:type,:value,:maxUses,:from,:until)
            """,new MapSqlParameterSource().addValue("id",id).addValue("trainer",trainerId).addValue("code",code)
                .addValue("type",type).addValue("value",value).addValue("maxUses",integer(request,"maxUses"))
                .addValue("from",date(request,"validFrom")).addValue("until",date(request,"validUntil")));
        return jdbc.queryForMap("SELECT * FROM commercial_coupons WHERE id=:id",Map.of("id",id));
    }

    @Transactional(readOnly = true)
    public Map<String,Object> quote(String serviceId,String couponCode,String referralCode) {
        Map<String,Object> service=jdbc.queryForMap("SELECT id,trainer_id trainerId,price,currency FROM commercial_services WHERE id=:id AND active=true",Map.of("id",serviceId));
        BigDecimal original=(BigDecimal)service.get("price"),discount=BigDecimal.ZERO;
        String couponId=null,referralId=null;
        if(couponCode!=null&&!couponCode.isBlank()){
            List<Map<String,Object>> rows=jdbc.queryForList("""
                SELECT id,discount_type discountType,discount_value discountValue FROM commercial_coupons
                WHERE trainer_id=:trainer AND upper(code)=upper(:code) AND active=true
                  AND (valid_from IS NULL OR valid_from<=CURRENT_TIMESTAMP) AND (valid_until IS NULL OR valid_until>=CURRENT_TIMESTAMP)
                  AND (max_uses IS NULL OR used_count<max_uses)
                """,Map.of("trainer",service.get("trainerId"),"code",couponCode));
            if(!rows.isEmpty()){Map<String,Object> c=rows.get(0);couponId=String.valueOf(c.get("id"));BigDecimal v=(BigDecimal)c.get("discountValue");discount="PERCENT".equals(c.get("discountType"))?original.multiply(v).divide(BigDecimal.valueOf(100)):v;}
        }
        if(referralCode!=null&&!referralCode.isBlank()){
            List<Map<String,Object>> rows=jdbc.queryForList("SELECT id,reward_type rewardType,reward_value rewardValue FROM commercial_referrals WHERE trainer_id=:trainer AND upper(code)=upper(:code) AND active=true",Map.of("trainer",service.get("trainerId"),"code",referralCode));
            if(!rows.isEmpty()&&"DISCOUNT".equals(rows.get(0).get("rewardType"))){referralId=String.valueOf(rows.get(0).get("id"));BigDecimal v=(BigDecimal)rows.get(0).get("rewardValue");discount=discount.add(v==null?BigDecimal.ZERO:v);}
        }
        if(discount.compareTo(original)>0) discount=original;
        return Map.of("serviceId",serviceId,"originalAmount",original,"discountAmount",discount,"finalAmount",original.subtract(discount),"currency",service.get("currency"),"couponId",couponId==null?"":couponId,"referralId",referralId==null?"":referralId);
    }

    @Transactional
    public Map<String,Object> checkoutIntent(String serviceId,Map<String,Object> request) {
        Map<String,Object> quote=quote(serviceId,text(request,"couponCode"),text(request,"referralCode"));
        String trainerId=String.valueOf(jdbc.queryForObject("SELECT trainer_id FROM commercial_services WHERE id=:id",Map.of("id",serviceId),String.class));
        String leadId=null;
        try { leadId=jdbc.queryForObject("SELECT id FROM growth_leads WHERE trainer_id=:trainer AND lower(email)=lower(:email) ORDER BY created_date DESC LIMIT 1",Map.of("trainer",trainerId,"email",requireText(request,"email")),String.class); } catch(Exception ignored){}
        String id=UUID.randomUUID().toString();
        jdbc.update("""
            INSERT INTO commercial_checkout_intents(id,trainer_id,service_id,lead_id,coupon_id,referral_id,customer_name,customer_email,customer_phone,original_amount,discount_amount,final_amount,currency,expires_at)
            VALUES(:id,:trainer,:service,:lead,:coupon,:referral,:name,:email,:phone,:original,:discount,:final,:currency,CURRENT_TIMESTAMP+INTERVAL '30 minutes')
            """,new MapSqlParameterSource().addValue("id",id).addValue("trainer",trainerId).addValue("service",serviceId).addValue("lead",leadId)
                .addValue("coupon",emptyToNull(quote.get("couponId"))).addValue("referral",emptyToNull(quote.get("referralId")))
                .addValue("name",requireText(request,"name")).addValue("email",requireText(request,"email")).addValue("phone",text(request,"phone"))
                .addValue("original",quote.get("originalAmount")).addValue("discount",quote.get("discountAmount")).addValue("final",quote.get("finalAmount")).addValue("currency",quote.get("currency")));
        event(trainerId,"CHECKOUT_INTENT_CREATED",text(request,"source"),leadId,id,(BigDecimal)quote.get("finalAmount"));
        Map<String,Object> gateway=createHostedCheckout(id,trainerId,serviceId,requireText(request,"name"),requireText(request,"email"),(BigDecimal)quote.get("finalAmount"),String.valueOf(quote.get("currency")));
        return Map.of("intentId",id,"status",gateway.getOrDefault("status","CREATED"),"quote",quote,
                "expiresAt",LocalDateTime.now().plusMinutes(30),"checkoutUrl",gateway.getOrDefault("checkoutUrl",""));
    }

    @Transactional
    public Map<String,Object> processPublicWebhook(String eventId,String resourceId,String signature,String requestId,Map<String,Object> payload){
        String event=eventId==null||eventId.isBlank()?resourceId:eventId;
        boolean valid=verifySignature(resourceId,signature,requestId);
        int inserted=jdbc.update("""
            INSERT INTO commercial_checkout_events(id,provider,event_id,resource_id,signature_valid,payload)
            VALUES(:id,'MERCADO_PAGO',:event,:resource,:valid,CAST(:payload AS jsonb))
            ON CONFLICT(provider,event_id) DO NOTHING
            """,new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("event",event)
                .addValue("resource",resourceId).addValue("valid",valid).addValue("payload",json(payload)));
        if(inserted==0)return Map.of("status","DUPLICATE");
        if(!valid&&!mercadoPagoWebhookSecret.isBlank())return Map.of("status","INVALID_SIGNATURE");
        try{
            JsonNode payment=getMercadoPayment(resourceId);
            String external=payment.path("external_reference").asText("");
            if(!external.startsWith("PUBLIC_INTENT:"))return Map.of("status","IGNORED");
            String intentId=external.substring("PUBLIC_INTENT:".length());
            String status=payment.path("status").asText("unknown");
            jdbc.update("""
                UPDATE commercial_checkout_intents SET gateway_status=:status,
                    status=CASE WHEN :status='approved' THEN 'PAID' WHEN :status IN ('rejected','cancelled') THEN 'FAILED' ELSE status END,
                    paid_at=CASE WHEN :status='approved' THEN CURRENT_TIMESTAMP ELSE paid_at END
                WHERE id=:id
                """,Map.of("status",status,"id",intentId));
            jdbc.update("UPDATE commercial_checkout_events SET intent_id=:intent,processed=true WHERE provider='MERCADO_PAGO' AND event_id=:event",
                    Map.of("intent",intentId,"event",event));
            return Map.of("status",status,"intentId",intentId);
        }catch(Exception e){
            jdbc.update("UPDATE commercial_checkout_events SET error_message=:error WHERE provider='MERCADO_PAGO' AND event_id=:event",
                    Map.of("error",e.getMessage()==null?"WEBHOOK_ERROR":e.getMessage(),"event",event));
            throw new IllegalStateException("Public checkout webhook failed",e);
        }
    }

    private Map<String,Object> createHostedCheckout(String intentId,String trainerId,String serviceId,String customerName,String email,BigDecimal amount,String currency){
        if(mercadoPagoToken==null||mercadoPagoToken.isBlank()||mercadoPagoNotificationUrl==null||mercadoPagoNotificationUrl.isBlank())
            return Map.of("status","CREATED");
        try{
            String body=objectMapper.writeValueAsString(Map.of(
                "items",List.of(Map.of("id",serviceId,"title","Team RK service","quantity",1,"currency_id",currency,"unit_price",amount)),
                "payer",Map.of("name",customerName,"email",email),
                "external_reference","PUBLIC_INTENT:"+intentId,
                "notification_url",mercadoPagoNotificationUrl,
                "back_urls",Map.of("success",frontendUrl+"/vendas/retorno?intent="+intentId+"&status=success",
                                   "pending",frontendUrl+"/vendas/retorno?intent="+intentId+"&status=pending",
                                   "failure",frontendUrl+"/vendas/retorno?intent="+intentId+"&status=failure"),
                "auto_return","approved"));
            HttpRequest req=HttpRequest.newBuilder().uri(URI.create("https://api.mercadopago.com/checkout/preferences"))
                .header("Authorization","Bearer "+mercadoPagoToken).header("Content-Type","application/json")
                .header("X-Idempotency-Key",intentId).POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response=httpClient.send(req,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()/100!=2)return Map.of("status","CREATED");
            JsonNode json=objectMapper.readTree(response.body());
            String preference=json.path("id").asText("");String url=json.path("init_point").asText("");
            jdbc.update("""
                UPDATE commercial_checkout_intents SET gateway_provider='MERCADO_PAGO',
                    gateway_reference=:reference,checkout_url=:url,status='CHECKOUT_CREATED'
                WHERE id=:id
                """,Map.of("reference",preference,"url",url,"id",intentId));
            return Map.of("status","CHECKOUT_CREATED","checkoutUrl",url==null?"":url);
        }catch(Exception e){return Map.of("status","CREATED");}
    }

    private JsonNode getMercadoPayment(String resourceId){
        try{
            HttpRequest req=HttpRequest.newBuilder().uri(URI.create("https://api.mercadopago.com/v1/payments/"+resourceId))
                .header("Authorization","Bearer "+mercadoPagoToken).GET().build();
            HttpResponse<String> response=httpClient.send(req,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()/100!=2)throw new IllegalStateException("Mercado Pago HTTP "+response.statusCode());
            return objectMapper.readTree(response.body());
        }catch(Exception e){throw new IllegalStateException("Mercado Pago lookup failed",e);}
    }

    private boolean verifySignature(String id,String signature,String requestId){
        if(mercadoPagoWebhookSecret==null||mercadoPagoWebhookSecret.isBlank())return true;
        if(signature==null||requestId==null||id==null)return false;
        String ts=null,v1=null;
        for(String part:signature.split(",")){String[] bits=part.trim().split("=",2);if(bits.length==2){if("ts".equals(bits[0]))ts=bits[1];if("v1".equals(bits[0]))v1=bits[1];}}
        if(ts==null||v1==null)return false;
        try{
            Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(mercadoPagoWebhookSecret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
            String manifest="id:"+id+";request-id:"+requestId+";ts:"+ts+";";
            String expected=HexFormat.of().formatHex(mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),v1.getBytes(StandardCharsets.UTF_8));
        }catch(Exception e){return false;}
    }

    @Transactional(readOnly = true)
    public Map<String,Object> metrics(UserPrincipal principal,int days) {
        String trainerId=trainerId(principal); int d=Math.max(1,Math.min(days,365));
        Map<String,Object> row=jdbc.queryForMap("""
            SELECT COUNT(*) FILTER(WHERE event_type='LEAD_CAPTURED') leads,
                   COUNT(*) FILTER(WHERE event_type='CHECKOUT_INTENT_CREATED') checkoutIntents,
                   COALESCE(SUM(value) FILTER(WHERE event_type='CHECKOUT_INTENT_CREATED'),0) checkoutValue
            FROM commercial_acquisition_events WHERE trainer_id=:trainer AND created_date>=CURRENT_TIMESTAMP-(:days*INTERVAL '1 day')
            """,Map.of("trainer",trainerId,"days",d));
        return Map.of("days",d,"summary",row);
    }

    private String trainerId(UserPrincipal p){
        if(p==null || !p.roles().contains("TRAINER")) throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        try {
            return jdbc.queryForObject(
                "SELECT id FROM trainer_profiles WHERE user_id=:user AND active=true",
                Map.of("user",p.id()),String.class);
        } catch(Exception e){throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);}
    }
    private void event(String trainer,String type,String source,String lead,String checkout,BigDecimal value){
        jdbc.update("""
            INSERT INTO commercial_acquisition_events(id,trainer_id,event_type,source,lead_id,checkout_intent_id,value)
            VALUES(:id,:trainer,:type,:source,:lead,:checkout,:value)
            """,new MapSqlParameterSource()
                .addValue("id",UUID.randomUUID().toString()).addValue("trainer",trainer)
                .addValue("type",type).addValue("source",source).addValue("lead",lead)
                .addValue("checkout",checkout).addValue("value",value));
    }
    private String requireText(Map<String,Object> m,String k){String v=text(m,k);if(v==null||v.isBlank())throw new IllegalArgumentException("Missing "+k);return v.trim();}
    private String text(Map<String,Object> m,String k){Object v=m.get(k);return v==null?null:String.valueOf(v).trim();}
    private String textOr(Map<String,Object> m,String k,String d){String v=text(m,k);return v==null||v.isBlank()?d:v;}
    private BigDecimal decimal(Object v){if(v==null)return null;if(v instanceof BigDecimal b)return b;if(v instanceof Number n)return BigDecimal.valueOf(n.doubleValue());return new BigDecimal(String.valueOf(v));}
    private Integer integer(Map<String,Object> m,String k){Object v=m.get(k);return v==null?null:((Number)v).intValue();}
    private LocalDateTime date(Map<String,Object> m,String k){String v=text(m,k);return v==null?null:LocalDateTime.parse(v);}
    private String enumValue(Object v,String d){return v==null?d:String.valueOf(v).trim().toUpperCase();}
    private String slug(String v){return v.toLowerCase().trim().replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","");}
    private String json(Object v){return v==null?"{}":String.valueOf(v);}
    private String emptyToNull(Object v){String s=v==null?null:String.valueOf(v);return s==null||s.isBlank()?null:s;}
}
