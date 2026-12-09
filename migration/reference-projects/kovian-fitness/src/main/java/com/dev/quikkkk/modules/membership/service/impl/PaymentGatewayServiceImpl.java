package com.dev.quikkkk.modules.membership.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.membership.dto.request.CreateCheckoutRequest;
import com.dev.quikkkk.modules.membership.dto.response.CheckoutResponse;
import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.membership.entity.Payment;
import com.dev.quikkkk.modules.membership.enums.MembershipStatus;
import com.dev.quikkkk.modules.membership.enums.PaymentCurrency;
import com.dev.quikkkk.modules.membership.enums.PaymentMethod;
import com.dev.quikkkk.modules.membership.enums.PaymentStatus;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.membership.repository.IPaymentRepository;
import com.dev.quikkkk.modules.membership.service.IMembershipService;
import com.dev.quikkkk.modules.membership.service.PaymentGatewayService;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_CANCELLED;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_EXPIRED;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_FROZEN;
import static com.dev.quikkkk.core.enums.ErrorCode.MEMBERSHIP_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.PAYMENT_VALIDATION_ERROR;
import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_MEMBERSHIP_NOT_FOUND;

@Service @Slf4j
public class PaymentGatewayServiceImpl implements PaymentGatewayService {
 private static final String PROVIDER="MERCADO_PAGO";
 private static final int MAX_WEBHOOK_PAYLOAD_BYTES=1024*1024;
 private static final int MAX_WEBHOOK_ID_LENGTH=180;
 private final IMembershipRepository memberships; private final IPaymentRepository payments; private final IMembershipService membershipService; private final ClientProfileUtils clients; private final NamedParameterJdbcTemplate jdbc; private final ObjectMapper mapper; private final ITrainingSessionRepository sessions; private final HttpClient http=HttpClient.newHttpClient();

 public PaymentGatewayServiceImpl(IMembershipRepository memberships,IPaymentRepository payments,IMembershipService membershipService,ClientProfileUtils clients,NamedParameterJdbcTemplate jdbc,ObjectMapper mapper,ITrainingSessionRepository sessions){ this.memberships=memberships; this.payments=payments; this.membershipService=membershipService; this.clients=clients; this.jdbc=jdbc; this.mapper=mapper; this.sessions=sessions; }
 @Value("${MERCADOPAGO_ACCESS_TOKEN:}") private String accessToken;
 @Value("${MERCADOPAGO_NOTIFICATION_URL:}") private String notificationUrl;
 @Value("${MERCADOPAGO_WEBHOOK_SECRET:}") private String webhookSecret;
 @Value("${FRONTEND_PUBLIC_URL:}") private String frontendUrl;

 @Override @Transactional public CheckoutResponse createCheckout(CreateCheckoutRequest request){
  if(request.getCurrency()!=PaymentCurrency.BRL) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
  if(accessToken==null||accessToken.isBlank()||notificationUrl==null||notificationUrl.isBlank()) throw new IllegalStateException("Mercado Pago gateway is not configured");
  ClientProfile client=clients.getCurrentClientProfile();
  String idempotency=request.getIdempotencyKey()==null||request.getIdempotencyKey().isBlank()?UUID.randomUUID().toString():request.getIdempotencyKey().trim();
  try {
   Map<String,Object> existing=jdbc.queryForMap("SELECT p.id payment_id,p.status payment_status,t.provider_preference_id,t.checkout_url,t.status tx_status FROM payment_gateway_transactions t JOIN payments p ON p.id=t.payment_id WHERE t.provider=:provider AND t.idempotency_key=:key",Map.of("provider",PROVIDER,"key",idempotency));
   String existingPayment=(String)existing.get("payment_id");
   Payment owner=payments.findById(existingPayment).orElseThrow(()->new BusinessException(PAYMENT_VALIDATION_ERROR));
   if(!owner.getClient().getId().equals(client.getId())) throw new BusinessException(CLIENT_MEMBERSHIP_NOT_FOUND);
   return CheckoutResponse.builder().paymentId(existingPayment).provider(PROVIDER).providerPreferenceId((String)existing.get("provider_preference_id")).checkoutUrl((String)existing.get("checkout_url")).status(owner.getStatus().name()).build();
  } catch (org.springframework.dao.EmptyResultDataAccessException ignored) {}
  Membership m=memberships.findByIdForUpdate(request.getMembershipId()).orElseThrow(()->new BusinessException(MEMBERSHIP_NOT_FOUND));
  if(!m.getClient().getId().equals(client.getId())) throw new BusinessException(CLIENT_MEMBERSHIP_NOT_FOUND);
  validateMembership(m);
  BigDecimal amount=m.getPlan()==null?null:m.getPlan().getPrice(); if(amount==null||amount.signum()<=0) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
  Payment p=Payment.builder().amount(amount).currency(PaymentCurrency.BRL).status(PaymentStatus.PENDING).method(PaymentMethod.OTHER).paymentDate(LocalDateTime.now()).dueDate(LocalDateTime.now().plusDays(1)).description(m.getPlan().getName()).client(client).membership(m).createdBy(client.getId()).build();
  p=payments.saveAndFlush(p); String key=idempotency;
  String body=preferenceBody(p,m,client); String raw=post("/checkout/preferences",body,key);
  try { JsonNode j=mapper.readTree(raw); String pref=text(j,"id"), url=text(j,"init_point"); if(url==null||url.isBlank()) throw new IllegalStateException("Checkout URL not returned");
   jdbc.update("INSERT INTO payment_gateway_transactions(id,payment_id,provider,provider_preference_id,idempotency_key,checkout_url,status,attempts,raw_response) VALUES(:id,:payment,:provider,:pref,:key,:url,'CREATED',1,CAST(:raw AS jsonb))",new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("payment",p.getId()).addValue("provider",PROVIDER).addValue("pref",pref).addValue("key",key).addValue("url",url).addValue("raw",raw));
   return CheckoutResponse.builder().paymentId(p.getId()).provider(PROVIDER).providerPreferenceId(pref).checkoutUrl(url).status(PaymentStatus.PENDING.name()).build();
  } catch(Exception e){ throw new IllegalStateException("Invalid Mercado Pago response",e); }
 }

 @Override @Transactional(readOnly = true)
 public CheckoutResponse getCheckoutStatus(String paymentId) {
  ClientProfile client=clients.getCurrentClientProfile();
  Payment p=payments.findById(paymentId).orElseThrow(()->new BusinessException(PAYMENT_VALIDATION_ERROR));
  if(!p.getClient().getId().equals(client.getId())) throw new BusinessException(CLIENT_MEMBERSHIP_NOT_FOUND);
  try {
   Map<String,Object> row=jdbc.queryForMap("SELECT provider_preference_id,checkout_url,status FROM payment_gateway_transactions WHERE payment_id=:payment AND provider=:provider",Map.of("payment",paymentId,"provider",PROVIDER));
   return CheckoutResponse.builder().paymentId(paymentId).provider(PROVIDER).providerPreferenceId((String)row.get("provider_preference_id")).checkoutUrl((String)row.get("checkout_url")).status(p.getStatus().name()).build();
  } catch (org.springframework.dao.EmptyResultDataAccessException e) {
   return CheckoutResponse.builder().paymentId(paymentId).provider(PROVIDER).status(p.getStatus().name()).build();
  }
 }

 @Override
 @Transactional
 public CheckoutResponse retryCheckout(String paymentId) {
  Payment p=payments.findByIdForUpdate(paymentId).orElseThrow(()->new BusinessException(PAYMENT_VALIDATION_ERROR));
  ClientProfile client=clients.getCurrentClientProfile();
  if(!p.getClient().getId().equals(client.getId())) throw new BusinessException(CLIENT_MEMBERSHIP_NOT_FOUND);
  if(p.getStatus()==PaymentStatus.PAID||p.getStatus()==PaymentStatus.REFUNDED) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
  Membership m=p.getMembership(); if(m==null||m.getPlan()==null) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
  String key=UUID.randomUUID().toString();
  String raw=post("/checkout/preferences",preferenceBody(p,m,client),key);
  try {
   JsonNode j=mapper.readTree(raw); String pref=text(j,"id"), url=text(j,"init_point");
   jdbc.update("UPDATE payment_gateway_transactions SET provider_preference_id=:pref,checkout_url=:url,status='RETRY_CREATED',attempts=attempts+1,last_error=NULL,last_modified_date=CURRENT_TIMESTAMP,raw_response=CAST(:raw AS jsonb) WHERE payment_id=:payment AND provider=:provider",
     new MapSqlParameterSource().addValue("pref",pref).addValue("url",url).addValue("raw",raw).addValue("payment",p.getId()).addValue("provider",PROVIDER));
   return CheckoutResponse.builder().paymentId(p.getId()).provider(PROVIDER).providerPreferenceId(pref).checkoutUrl(url).status(p.getStatus().name()).build();
  } catch(Exception e){ jdbc.update("UPDATE payment_gateway_transactions SET attempts=attempts+1,last_error=:error,last_modified_date=CURRENT_TIMESTAMP WHERE payment_id=:payment AND provider=:provider",Map.of("error",e.getMessage()==null?"ERROR":e.getMessage(),"payment",p.getId(),"provider",PROVIDER)); throw new IllegalStateException("Could not retry checkout",e); }
 }

 @Override
 @Transactional
 public CheckoutResponse reconcilePayment(String paymentId) {
  Payment p=payments.findByIdForUpdate(paymentId).orElseThrow(()->new BusinessException(PAYMENT_VALIDATION_ERROR));
  authorizeOperationalAccess(p);
  Map<String,Object> row;
  try { row=jdbc.queryForMap("SELECT provider_payment_id FROM payment_gateway_transactions WHERE payment_id=:payment AND provider=:provider",Map.of("payment",paymentId,"provider",PROVIDER)); }
  catch(org.springframework.dao.EmptyResultDataAccessException e){ return getCheckoutStatusForPayment(p); }
  String external=String.valueOf(row.get("provider_payment_id")); if(external==null||external.isBlank()||"null".equals(external)) return getCheckoutStatusForPayment(p);
  JsonNode j=getPayment(external); applyProviderStatus(p,j,external);
  return getCheckoutStatusForPayment(p);
 }

 @Override
 @Transactional
 public CheckoutResponse refundPayment(String paymentId) {
  Payment p=payments.findByIdForUpdate(paymentId).orElseThrow(()->new BusinessException(PAYMENT_VALIDATION_ERROR));
  authorizeOperationalAccess(p);
  if(p.getStatus()!=PaymentStatus.PAID) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
  String external;
  try { external=String.valueOf(jdbc.queryForMap("SELECT provider_payment_id FROM payment_gateway_transactions WHERE payment_id=:payment AND provider=:provider",Map.of("payment",paymentId,"provider",PROVIDER)).get("provider_payment_id")); }
  catch(org.springframework.dao.EmptyResultDataAccessException e){ throw new BusinessException(PAYMENT_VALIDATION_ERROR); }
  if(external==null||external.isBlank()||"null".equals(external)) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
  try {
   HttpRequest req=HttpRequest.newBuilder().uri(URI.create("https://api.mercadopago.com/v1/payments/"+external+"/refunds")).header("Authorization","Bearer "+accessToken).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString("{}")).build();
   HttpResponse<String> response=http.send(req,HttpResponse.BodyHandlers.ofString());
   if(response.statusCode()/100!=2) throw new IllegalStateException("Mercado Pago refund HTTP "+response.statusCode());
   p.setStatus(PaymentStatus.REFUNDED); payments.save(p);
   jdbc.update("UPDATE payment_gateway_transactions SET status='REFUNDED',refunded_at=CURRENT_TIMESTAMP,last_modified_date=CURRENT_TIMESTAMP,raw_response=CAST(:raw AS jsonb) WHERE payment_id=:payment AND provider=:provider",Map.of("raw",response.body(),"payment",paymentId,"provider",PROVIDER));
   return getCheckoutStatusForPayment(p);
  } catch(Exception e){ throw new IllegalStateException("Mercado Pago refund failed",e); }
 }

 private void authorizeOperationalAccess(Payment p) {
  if(SecurityUtils.isAdmin()) return;
  if(SecurityUtils.isTrainer() && sessions.existsSessionWithTrainerUserAndClient(SecurityUtils.getCurrentUserId(),p.getClient().getId())) return;
  if(SecurityUtils.isClient() && p.getClient().getUser().getId().equals(SecurityUtils.getCurrentUserId())) return;
  throw new org.springframework.security.access.AccessDeniedException("Sem permissão para operar este pagamento.");
 }
 private CheckoutResponse getCheckoutStatusForPayment(Payment p) {
  try { Map<String,Object> row=jdbc.queryForMap("SELECT provider_preference_id,checkout_url FROM payment_gateway_transactions WHERE payment_id=:payment AND provider=:provider",Map.of("payment",p.getId(),"provider",PROVIDER));
   return CheckoutResponse.builder().paymentId(p.getId()).provider(PROVIDER).providerPreferenceId((String)row.get("provider_preference_id")).checkoutUrl((String)row.get("checkout_url")).status(p.getStatus().name()).build();
  } catch(org.springframework.dao.EmptyResultDataAccessException e){ return CheckoutResponse.builder().paymentId(p.getId()).provider(PROVIDER).status(p.getStatus().name()).build(); }
 }
 private void applyProviderStatus(Payment p,JsonNode j,String external) {
  BigDecimal amount=j.path("transaction_amount").isNumber()?j.get("transaction_amount").decimalValue():null;
  String currency=text(j,"currency_id"); if(amount==null||amount.compareTo(p.getAmount())!=0||!PaymentCurrency.BRL.name().equals(currency)) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
  String status=text(j,"status");
  if("approved".equals(status)){ if(p.getStatus()!=PaymentStatus.PAID){p.setStatus(PaymentStatus.PAID);p.setPaidAt(LocalDateTime.now());p.setTransactionHash(external);p.setMethod(resolveMethod(text(j,"payment_type_id")));payments.save(p);if(p.getMembership()!=null)membershipService.processSuccessfulPayment(p.getMembership().getId(),p);} }
  else if("rejected".equals(status)||"cancelled".equals(status)){p.setStatus(PaymentStatus.FAILED);p.setTransactionHash(external);payments.save(p);}
  else {p.setStatus(PaymentStatus.PENDING);p.setTransactionHash(external);payments.save(p);}
  jdbc.update("UPDATE payment_gateway_transactions SET status=:status,last_modified_date=CURRENT_TIMESTAMP,raw_response=CAST(:raw AS jsonb) WHERE payment_id=:payment AND provider=:provider",new MapSqlParameterSource().addValue("status",status==null?"UNKNOWN":status).addValue("raw",j.toString()).addValue("payment",p.getId()).addValue("provider",PROVIDER));
 }

 @Override @Transactional public void processMercadoPagoWebhook(String eventId,String eventType,String resourceId,String signature,String requestId,String payload){
  validateWebhookMetadata(eventId,eventType,resourceId,payload);
  if(resourceId==null||resourceId.isBlank()) return; String event=eventId==null||eventId.isBlank()?resourceId:eventId; boolean valid=verify(resourceId,signature,requestId);
  int inserted=jdbc.update("INSERT INTO payment_gateway_webhook_events(id,provider,event_id,event_type,resource_id,signature_valid,payload) VALUES(:id,:provider,:event,:type,:resource,:valid,CAST(:payload AS jsonb)) ON CONFLICT (provider,event_id) DO NOTHING",new MapSqlParameterSource().addValue("id",UUID.randomUUID().toString()).addValue("provider",PROVIDER).addValue("event",event).addValue("type",eventType).addValue("resource",resourceId).addValue("valid",valid).addValue("payload",payload==null||payload.isBlank()?"{}":payload));
  if(inserted==0) return; if(!valid&&webhookSecret!=null&&!webhookSecret.isBlank()){error(event,"INVALID_SIGNATURE");return;}
  try { JsonNode j=getPayment(resourceId); String external=text(j,"external_reference"); if(external==null||external.isBlank()){error(event,"MISSING_EXTERNAL_REFERENCE");return;}
   Payment p=payments.findByIdForUpdate(external).orElseThrow(()->new BusinessException(PAYMENT_VALIDATION_ERROR)); BigDecimal amount=j.path("transaction_amount").isNumber()?j.get("transaction_amount").decimalValue():null; String currency=text(j,"currency_id");
   if(amount==null||amount.compareTo(p.getAmount())!=0||!PaymentCurrency.BRL.name().equals(currency)){error(event,"AMOUNT_OR_CURRENCY_MISMATCH");return;}
   String status=text(j,"status"); if("approved".equals(status)){ if(p.getStatus()!=PaymentStatus.PAID){p.setStatus(PaymentStatus.PAID);p.setPaidAt(LocalDateTime.now());p.setTransactionHash(resourceId);p.setMethod(resolveMethod(text(j,"payment_type_id")));payments.save(p);membershipService.processSuccessfulPayment(p.getMembership().getId(),p);} }
   else if("rejected".equals(status)||"cancelled".equals(status)){p.setStatus(PaymentStatus.FAILED);p.setTransactionHash(resourceId);payments.save(p);} else {p.setStatus(PaymentStatus.PENDING);p.setTransactionHash(resourceId);payments.save(p);}
   jdbc.update("UPDATE payment_gateway_transactions SET provider_payment_id=:pid,status=:status,last_modified_date=CURRENT_TIMESTAMP,raw_response=CAST(:raw AS jsonb) WHERE payment_id=:payment AND provider=:provider",new MapSqlParameterSource().addValue("pid",resourceId).addValue("status",status==null?"UNKNOWN":status).addValue("raw",j.toString()).addValue("payment",p.getId()).addValue("provider",PROVIDER));
   jdbc.update("UPDATE payment_gateway_webhook_events SET processed=true,processed_date=CURRENT_TIMESTAMP WHERE provider=:provider AND event_id=:event",Map.of("provider",PROVIDER,"event",event));
  } catch(Exception e){log.error("Mercado Pago webhook failed: {}",resourceId,e);error(event,e.getMessage());}
 }

 private void validateWebhookMetadata(String eventId,String eventType,String resourceId,String payload){
  if(resourceId==null||resourceId.isBlank()) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
  if(eventId!=null&&eventId.length()>MAX_WEBHOOK_ID_LENGTH) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
  if(resourceId.length()>MAX_WEBHOOK_ID_LENGTH) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
  if(eventType!=null&&eventType.length()>80) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
  if(payload!=null&&payload.getBytes(StandardCharsets.UTF_8).length>MAX_WEBHOOK_PAYLOAD_BYTES) throw new BusinessException(PAYMENT_VALIDATION_ERROR);
 }
 private void validateMembership(Membership m){if(m.getStatus()==MembershipStatus.ACTIVE)throw new BusinessException(PAYMENT_VALIDATION_ERROR);if(m.getStatus()==MembershipStatus.EXPIRED)throw new BusinessException(MEMBERSHIP_EXPIRED);if(m.getStatus()==MembershipStatus.CANCELLED)throw new BusinessException(MEMBERSHIP_CANCELLED);if(m.getStatus()==MembershipStatus.FROZEN)throw new BusinessException(MEMBERSHIP_FROZEN);if(m.getPlan()==null)throw new BusinessException(PAYMENT_VALIDATION_ERROR);}
 private String preferenceBody(Payment p,Membership m,ClientProfile c){try{return mapper.writeValueAsString(Map.of("items",List.of(Map.of("id",m.getId(),"title",m.getPlan().getName(),"quantity",1,"currency_id","BRL","unit_price",p.getAmount())),"payer",Map.of("email",c.getUser().getEmail()),"external_reference",p.getId(),"notification_url",notificationUrl,"back_urls",Map.of("success",frontendUrl+"/financeiro?payment=success&paymentId="+p.getId(),"pending",frontendUrl+"/financeiro?payment=pending&paymentId="+p.getId(),"failure",frontendUrl+"/financeiro?payment=failure&paymentId="+p.getId()),"auto_return","approved"));}catch(Exception e){throw new IllegalStateException("Could not build checkout",e);}}
 private String post(String path,String body,String key){try{HttpRequest r=HttpRequest.newBuilder().uri(URI.create("https://api.mercadopago.com"+path)).header("Authorization","Bearer "+accessToken).header("Content-Type","application/json").header("X-Idempotency-Key",key).POST(HttpRequest.BodyPublishers.ofString(body)).build();HttpResponse<String>x=http.send(r,HttpResponse.BodyHandlers.ofString());if(x.statusCode()/100!=2)throw new IllegalStateException("Mercado Pago HTTP "+x.statusCode());return x.body();}catch(Exception e){throw new IllegalStateException("Mercado Pago request failed",e);}}
 private JsonNode getPayment(String id){try{HttpRequest r=HttpRequest.newBuilder().uri(URI.create("https://api.mercadopago.com/v1/payments/"+id)).header("Authorization","Bearer "+accessToken).GET().build();HttpResponse<String>x=http.send(r,HttpResponse.BodyHandlers.ofString());if(x.statusCode()/100!=2)throw new IllegalStateException("Mercado Pago lookup HTTP "+x.statusCode());return mapper.readTree(x.body());}catch(Exception e){throw new IllegalStateException("Mercado Pago lookup failed",e);}}
 private boolean verify(String id,String signature,String requestId){if(webhookSecret==null||webhookSecret.isBlank())return true;if(signature==null||requestId==null)return false;String ts=null,v1=null;for(String part:signature.split(",")){String[] p=part.trim().split("=",2);if(p.length==2){if("ts".equals(p[0]))ts=p[1];if("v1".equals(p[0]))v1=p[1];}}if(ts==null||v1==null)return false;try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));String manifest="id:"+id+";request-id:"+requestId+";ts:"+ts+";";String expected=HexFormat.of().formatHex(mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8)));return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),v1.getBytes(StandardCharsets.UTF_8));}catch(Exception e){return false;}}
 private PaymentMethod resolveMethod(String t){if("bank_transfer".equalsIgnoreCase(t)||"pix".equalsIgnoreCase(t))return PaymentMethod.PIX;if("credit_card".equalsIgnoreCase(t)||"debit_card".equalsIgnoreCase(t))return PaymentMethod.CARD;return PaymentMethod.OTHER;}
 private String text(JsonNode n,String f){JsonNode v=n.get(f);return v==null||v.isNull()?null:v.asText();}
 private void error(String event,String msg){jdbc.update("UPDATE payment_gateway_webhook_events SET error_message=:error WHERE provider=:provider AND event_id=:event",Map.of("error",msg==null?"ERROR":msg,"provider",PROVIDER,"event",event));}
}