package com.dev.quikkkk.modules.nutrition.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.nutrition.service.NutritionJourneyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/nutrition/journey")
@RequiredArgsConstructor
public class NutritionJourneyController {
    private final NutritionJourneyService service;

    @GetMapping("/preferences/me")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Map<String,Object>> myPreferences(@AuthenticationPrincipal UserPrincipal p) {
        return ResponseEntity.ok(service.getPreferences(p, service.clientIdForPrincipal(p)));
    }

    @PutMapping("/preferences/me")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Map<String,Object>> savePreferences(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> request) {
        return ResponseEntity.ok(service.savePreferences(p, service.clientIdForPrincipal(p), request));
    }

    @GetMapping("/preferences/client/{clientId}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<Map<String,Object>> preferences(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId) {
        return ResponseEntity.ok(service.getPreferences(p, clientId));
    }

    @GetMapping("/adherence/me")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Map<String,Object>> myAdherence(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="30") int days) {
        return ResponseEntity.ok(service.adherence(p, service.clientIdForPrincipal(p), days));
    }

    @GetMapping("/adherence/client/{clientId}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<Map<String,Object>> adherence(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@RequestParam(defaultValue="30") int days) {
        return ResponseEntity.ok(service.adherence(p, clientId, days));
    }

    @PostMapping("/feedback/me/{mealPlanId}")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Map<String,Object>> feedback(@AuthenticationPrincipal UserPrincipal p,@PathVariable String mealPlanId,@RequestBody Map<String,Object> request) {
        return ResponseEntity.ok(service.saveFeedback(p, service.clientIdForPrincipal(p), mealPlanId, request));
    }

    @PostMapping("/shopping-lists/me/meal-plan/{mealPlanId}")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Map<String,Object>> generateShopping(@AuthenticationPrincipal UserPrincipal p,@PathVariable String mealPlanId) {
        return ResponseEntity.ok(service.generateShoppingList(p, service.clientIdForPrincipal(p), mealPlanId));
    }

    @GetMapping("/shopping-lists/me/{listId}")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Map<String,Object>> shopping(@AuthenticationPrincipal UserPrincipal p,@PathVariable String listId) {
        return ResponseEntity.ok(service.getShoppingList(p, service.clientIdForPrincipal(p), listId));
    }

    @PatchMapping("/shopping-lists/me/items/{itemId}")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<Map<String,Object>> toggle(@AuthenticationPrincipal UserPrincipal p,@PathVariable String itemId,@RequestParam boolean checked) {
        return ResponseEntity.ok(service.toggleShoppingItem(p, service.clientIdForPrincipal(p), itemId, checked));
    }
}
