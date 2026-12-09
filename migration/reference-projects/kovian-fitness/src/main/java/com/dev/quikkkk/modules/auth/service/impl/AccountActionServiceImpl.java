package com.dev.quikkkk.modules.auth.service.impl;

import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.core.ratelimit.IRateLimitService;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.core.utils.ServiceUtils;
import com.dev.quikkkk.modules.auth.dto.request.ChangePasswordRequest;
import com.dev.quikkkk.modules.auth.dto.request.ResetPasswordRequest;
import com.dev.quikkkk.modules.auth.entity.VerificationToken;
import com.dev.quikkkk.modules.auth.enums.TokenType;
import com.dev.quikkkk.modules.auth.repository.IVerificationTokenRepository;
import com.dev.quikkkk.modules.auth.service.IAccountActionService;
import com.dev.quikkkk.modules.auth.service.IVerificationTokenService;
import com.dev.quikkkk.modules.notification.service.IEmailService;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static com.dev.quikkkk.core.enums.ErrorCode.EMAIL_ALREADY_VERIFIED;
import static com.dev.quikkkk.core.enums.ErrorCode.INVALID_CREDENTIALS;
import static com.dev.quikkkk.core.enums.ErrorCode.PASSWORD_MISMATCH;
import static com.dev.quikkkk.core.enums.ErrorCode.VERIFICATION_TOKEN_EXPIRED;
import static com.dev.quikkkk.core.enums.ErrorCode.VERIFICATION_TOKEN_INVALID;
import static com.dev.quikkkk.core.enums.ErrorCode.VERIFICATION_TOKEN_TYPE_INVALID;

@Service
@Transactional
public class AccountActionServiceImpl implements IAccountActionService {
    private static final Logger log = LoggerFactory.getLogger(AccountActionServiceImpl.class);

    private final IVerificationTokenRepository tokenRepository;
    private final ServiceUtils serviceUtils;
    private final IVerificationTokenService verificationTokenService;
    private final IEmailService emailService;
    private final IRateLimitService rateLimitService;
    private final IUserRepository userRepository;
    private final MessageMapper messageMapper;
    private final PasswordEncoder passwordEncoder;

    public AccountActionServiceImpl(
            IVerificationTokenRepository tokenRepository,
            ServiceUtils serviceUtils,
            IVerificationTokenService verificationTokenService,
            IEmailService emailService,
            IRateLimitService rateLimitService,
            IUserRepository userRepository,
            MessageMapper messageMapper,
            PasswordEncoder passwordEncoder
    ) {
        this.tokenRepository = tokenRepository;
        this.serviceUtils = serviceUtils;
        this.verificationTokenService = verificationTokenService;
        this.emailService = emailService;
        this.rateLimitService = rateLimitService;
        this.userRepository = userRepository;
        this.messageMapper = messageMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public MessageResponse verifyEmail(String token) {
        VerificationToken tokenEntity = getValidToken(token, TokenType.EMAIL_VERIFICATION);
        User user = tokenEntity.getUser();

        user.setEnabled(true);

        if (tokenRepository.consumeToken(token, TokenType.EMAIL_VERIFICATION, LocalDateTime.now()) != 1) {
            throw new BusinessException(VERIFICATION_TOKEN_INVALID);
        }

        userRepository.save(user);
        return messageMapper.message("Email verified successfully!");
    }

    @Override
    public MessageResponse resendVerificationCode(String email) {
        rateLimitService.checkResendVerificationLimit(email);

        User user = serviceUtils.getUserByEmailOrThrow(email);
        if (user.isEnabled()) {
            throw new BusinessException(EMAIL_ALREADY_VERIFIED);
        }

        String token = verificationTokenService.createVerificationCode(
                TokenType.EMAIL_VERIFICATION,
                user.getId()
        );
        emailService.sendVerificationEmail(email, token);

        return messageMapper.message("Verification email sent!");
    }

    @Override
    public MessageResponse forgotPassword(String email) {
        rateLimitService.checkForgotPasswordLimit(email);

        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            String token = verificationTokenService.createVerificationCode(
                    TokenType.PASSWORD_RESET,
                    user.getId()
            );
            emailService.sendForgotPasswordEmail(email, token);
            log.info("Password reset email dispatched for: {}", user.getEmail());
        });

        return messageMapper.message(
                "If an account with this email exists, a password link has been sent."
        );
    }

    @Override
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException(PASSWORD_MISMATCH);
        }

        VerificationToken tokenEntity = getValidToken(
                request.getToken(),
                TokenType.PASSWORD_RESET
        );
        User user = tokenEntity.getUser();

        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.incrementCredentialVersion();

        if (tokenRepository.consumeToken(
                request.getToken(),
                TokenType.PASSWORD_RESET,
                LocalDateTime.now()
        ) != 1) {
            throw new BusinessException(VERIFICATION_TOKEN_INVALID);
        }

        userRepository.save(user);
        return messageMapper.message("Password has been reset successfully!");
    }

    @Override
    public MessageResponse changePassword(ChangePasswordRequest request) {
        User user = currentUser();

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BusinessException(INVALID_CREDENTIALS);
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException(PASSWORD_MISMATCH);
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BusinessException(PASSWORD_MISMATCH);
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.incrementCredentialVersion();
        userRepository.save(user);

        return messageMapper.message("Password changed successfully!");
    }

    private User currentUser() {
        String userId = SecurityUtils.getCurrentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(
                        com.dev.quikkkk.core.enums.ErrorCode.USER_NOT_FOUND
                ));
    }

    private VerificationToken getValidToken(String token, TokenType expectedType) {
        VerificationToken tokenEntity = tokenRepository.findByTokenAndUsedFalse(token)
                .orElseThrow(() -> new BusinessException(VERIFICATION_TOKEN_INVALID));

        if (tokenEntity.getType() != expectedType) {
            throw new BusinessException(VERIFICATION_TOKEN_TYPE_INVALID);
        }

        if (tokenEntity.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(VERIFICATION_TOKEN_EXPIRED);
        }

        return tokenEntity;
    }
}
