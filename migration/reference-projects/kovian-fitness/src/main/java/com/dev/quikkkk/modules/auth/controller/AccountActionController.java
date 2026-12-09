package com.dev.quikkkk.modules.auth.controller;

import com.dev.quikkkk.modules.auth.dto.request.ChangePasswordRequest;
import com.dev.quikkkk.modules.auth.dto.request.ResetPasswordRequest;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.modules.auth.service.IAccountActionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/account-action")
@RequiredArgsConstructor
public class AccountActionController {
    private final IAccountActionService accountActionService;
    @GetMapping("/verify-email") public ResponseEntity<MessageResponse> verifyEmail(@RequestParam String token){return ResponseEntity.ok(accountActionService.verifyEmail(token));}
    @GetMapping("/resend-verification") public ResponseEntity<MessageResponse> resendVerificationCode(@RequestParam String email){return ResponseEntity.ok(accountActionService.resendVerificationCode(email));}
    @GetMapping("/forgot-password") public ResponseEntity<MessageResponse> forgotPassword(@RequestParam String email){return ResponseEntity.ok(accountActionService.forgotPassword(email));}
    @PostMapping("/reset-password") public ResponseEntity<MessageResponse> resetPassword(@RequestBody @Valid ResetPasswordRequest request){return ResponseEntity.ok(accountActionService.resetPassword(request));}
    @PostMapping("/change-password") public ResponseEntity<MessageResponse> changePassword(@RequestBody @Valid ChangePasswordRequest request){return ResponseEntity.ok(accountActionService.changePassword(request));}
}
