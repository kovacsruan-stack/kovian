package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.DigitalCommerceService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/digital-commerce")
public class DigitalCommerceController{
 private final DigitalCommerceService service;
 public DigitalCommerceController(DigitalCommerceService service){this.service=service;}

 @GetMapping("/catalog")
 public List<Map<String,Object>> catalog(@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.catalog(page,size);}

 @GetMapping("/purchases")
 public List<Map<String,Object>> purchases(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.myPurchases(p,page,size);}

 @PostMapping("/products/{productId}/purchases")
 public Map<String,Object> purchase(@AuthenticationPrincipal UserPrincipal p,@PathVariable String productId,@RequestBody(required=false)Map<String,String> body){
  return service.createPurchase(p,productId,body==null?null:body.get("paymentId"));
 }
}
