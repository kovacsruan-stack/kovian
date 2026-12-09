package com.dev.quikkkk.modules.commercial.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.commercial.service.CommercialMarketplaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/commercial")
@RequiredArgsConstructor
public class CommercialMarketplaceController {
    private final CommercialMarketplaceService service;

    @GetMapping("/public/trainers/{slug}")
    public ResponseEntity<?> profile(@PathVariable String slug){ return ResponseEntity.ok(service.publicProfile(slug)); }

    @PostMapping("/public/trainers/{slug}/leads")
    public ResponseEntity<?> lead(@PathVariable String slug,@RequestBody Map<String,Object> request,@RequestParam(defaultValue="PUBLIC_PROFILE") String source){ return ResponseEntity.ok(service.captureLead(slug,request,source)); }

    @GetMapping("/public/services/{serviceId}/quote")
    public ResponseEntity<?> quote(@PathVariable String serviceId,@RequestParam(required=false) String coupon,@RequestParam(required=false) String referral){ return ResponseEntity.ok(service.quote(serviceId,coupon,referral)); }

    @PostMapping("/public/services/{serviceId}/checkout-intents")
    public ResponseEntity<?> checkout(@PathVariable String serviceId,@RequestBody Map<String,Object> request){ return ResponseEntity.ok(service.checkoutIntent(serviceId,request)); }

    @GetMapping("/services")
    @PreAuthorize("hasRole('TRAINER')")
    public ResponseEntity<?> services(@AuthenticationPrincipal UserPrincipal p){ return ResponseEntity.ok(Map.of("services",service.services(p))); }

    @PostMapping("/services")
    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    public ResponseEntity<?> createService(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> request){ return ResponseEntity.ok(service.createService(p,request)); }

    @GetMapping("/leads")
    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    public ResponseEntity<?> leads(@AuthenticationPrincipal UserPrincipal p){ return ResponseEntity.ok(Map.of("leads",service.pipeline(p))); }

    @PatchMapping("/leads/{leadId}/stage")
    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    public ResponseEntity<?> stage(@AuthenticationPrincipal UserPrincipal p,@PathVariable String leadId,@RequestParam String value){ return ResponseEntity.ok(service.moveLead(p,leadId,value)); }

    @PostMapping("/coupons")
    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    public ResponseEntity<?> coupon(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> request){ return ResponseEntity.ok(service.createCoupon(p,request)); }

    @PostMapping("/public/webhooks/mercadopago")
    public ResponseEntity<?> publicWebhook(
            @RequestHeader(value="x-signature",required=false) String signature,
            @RequestHeader(value="x-request-id",required=false) String requestId,
            @RequestParam(value="id",required=false) String queryId,
            @RequestParam(value="data.id",required=false) String dataId,
            @RequestParam(value="type",required=false) String type,
            @RequestBody(required=false) Map<String,Object> body) {
        String resourceId = dataId;
        if(resourceId==null && body!=null && body.get("data") instanceof Map<?,?> data) resourceId=String.valueOf(data.get("id"));
        if(resourceId==null) resourceId=queryId;
        String eventId=body==null?resourceId:String.valueOf(body.getOrDefault("id",resourceId));
        return ResponseEntity.ok(service.processPublicWebhook(eventId,resourceId,signature,requestId,body==null?Map.of("type",type):body));
    }

    @GetMapping("/metrics")
    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    public ResponseEntity<?> metrics(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="30") int days){ return ResponseEntity.ok(service.metrics(p,days)); }
}
