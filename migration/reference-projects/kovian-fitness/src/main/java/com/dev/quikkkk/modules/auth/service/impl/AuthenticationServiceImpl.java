package com.dev.quikkkk.modules.auth.service.impl;

import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.core.ratelimit.IRateLimitService;
import com.dev.quikkkk.core.utils.ServiceUtils;
import com.dev.quikkkk.modules.auth.dto.request.LoginRequest;
import com.dev.quikkkk.modules.auth.dto.request.RefreshTokenRequest;
import com.dev.quikkkk.modules.auth.dto.request.RegistrationRequest;
import com.dev.quikkkk.modules.auth.dto.response.AuthenticationResponse;
import com.dev.quikkkk.modules.auth.enums.JwtTokenType;
import com.dev.quikkkk.modules.auth.enums.TokenType;
import com.dev.quikkkk.modules.auth.mapper.AuthenticationMapper;
import com.dev.quikkkk.modules.auth.service.IAuthenticationService;
import com.dev.quikkkk.modules.auth.service.IJwtService;
import com.dev.quikkkk.modules.auth.service.ITokenBlacklistService;
import com.dev.quikkkk.modules.auth.service.IVerificationTokenService;
import com.dev.quikkkk.modules.notification.service.IEmailService;
import com.dev.quikkkk.modules.user.entity.Role;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.enums.RoleName;
import com.dev.quikkkk.modules.user.mapper.UserMapper;
import com.dev.quikkkk.modules.user.repository.IRoleRepository;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

import static com.dev.quikkkk.core.enums.ErrorCode.ACCOUNT_DISABLED;
import static com.dev.quikkkk.core.enums.ErrorCode.EMAIL_ALREADY_EXISTS;
import static com.dev.quikkkk.core.enums.ErrorCode.INVALID_CREDENTIALS;
import static com.dev.quikkkk.core.enums.ErrorCode.ROLE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.TOKEN_BLACKLISTED;
import static com.dev.quikkkk.core.enums.ErrorCode.TOKEN_EXPIRED;
import static com.dev.quikkkk.core.enums.ErrorCode.TOKEN_INVALID;

@Service
@Transactional(readOnly = true)
public class AuthenticationServiceImpl implements IAuthenticationService {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationServiceImpl.class);
    private static final String TOKEN_TYPE = "Bearer ";

    private final IUserRepository userRepository;
    private final IRoleRepository roleRepository;
    private final IJwtService jwtService;
    private final IEmailService emailService;
    private final ServiceUtils serviceUtils;
    private final IVerificationTokenService verificationTokenService;
    private final ITokenBlacklistService tokenBlacklistService;
    private final IRateLimitService rateLimitService;
    private final AuthenticationManager authenticationManager;
    private final UserMapper userMapper;
    private final MessageMapper messageMapper;
    private final AuthenticationMapper authMapper;

    public AuthenticationServiceImpl(
            IUserRepository userRepository,
            IRoleRepository roleRepository,
            IJwtService jwtService,
            IEmailService emailService,
            ServiceUtils serviceUtils,
            IVerificationTokenService verificationTokenService,
            ITokenBlacklistService tokenBlacklistService,
            IRateLimitService rateLimitService,
            AuthenticationManager authenticationManager,
            UserMapper userMapper,
            MessageMapper messageMapper,
            AuthenticationMapper authMapper
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.serviceUtils = serviceUtils;
        this.verificationTokenService = verificationTokenService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.rateLimitService = rateLimitService;
        this.authenticationManager = authenticationManager;
        this.userMapper = userMapper;
        this.messageMapper = messageMapper;
        this.authMapper = authMapper;
    }

    @Override
    @Transactional
    public AuthenticationResponse login(LoginRequest request, String ipAddress) {
        final String email = request.getEmail() == null ? "" : request.getEmail().trim();

        rateLimitService.checkLoginAttempts(ipAddress, email);

        try {
            User user = userRepository.findByEmailWithRoles(email)
                    .orElseThrow(() -> new BusinessException(INVALID_CREDENTIALS));

            if (!user.isEnabled()) {
                throw new BusinessException(ACCOUNT_DISABLED);
            }

            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.getPassword())
            );

            String accessToken = jwtService.generateAccessToken(user);
            String refreshToken = jwtService.generateRefreshToken(user);

            rateLimitService.resetLoginAttempts(ipAddress, email);
            return authMapper.toResponse(accessToken, refreshToken, TOKEN_TYPE);
        } catch (Exception e) {
            rateLimitService.incrementLoginAttempts(ipAddress, email);
            throw e;
        }
    }

    @Override
    public AuthenticationResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();

        if (!jwtService.isRefreshToken(refreshToken)) {
            throw new BusinessException(TOKEN_INVALID);
        }
        if (tokenBlacklistService.isTokenBlacklisted(refreshToken)) {
            throw new BusinessException(TOKEN_BLACKLISTED);
        }
        if (jwtService.isTokenExpired(refreshToken)) {
            throw new BusinessException(TOKEN_EXPIRED);
        }

        String userId = jwtService.extractUserId(refreshToken);
        long tokenCredentialVersion = jwtService.extractCredentialVersion(refreshToken);

        User user = serviceUtils.getUserByIdOrThrow(userId);

        if (!user.isEnabled() || user.getCredentialVersion() != tokenCredentialVersion) {
            throw new BusinessException(TOKEN_INVALID);
        }

        tokenBlacklistService.blacklistToken(refreshToken);

        String newAccessToken = jwtService.generateAccessToken(user);
        String newRefreshToken = jwtService.generateRefreshToken(user);

        return authMapper.toResponse(newAccessToken, newRefreshToken, TOKEN_TYPE);
    }

    @Override
    @Transactional
    public MessageResponse register(RegistrationRequest request) {
        checkUserEmail(request.getEmail());

        Role defaultRole = roleRepository.findByName(RoleName.CLIENT.name())
                .orElseThrow(() -> new BusinessException(ROLE_NOT_FOUND));

        Set<Role> roles = new HashSet<>();
        roles.add(defaultRole);

        User user = userMapper.toUser(request, roles);
        userRepository.save(user);

        String token = verificationTokenService.createVerificationCode(
                TokenType.EMAIL_VERIFICATION,
                user.getId()
        );
        emailService.sendVerificationEmail(user.getEmail(), token);

        return messageMapper.message("User registered successfully");
    }

    @Override
    public MessageResponse logout(String accessToken) {
        tokenBlacklistService.blacklistToken(accessToken);
        return messageMapper.message("User logged out.");
    }

    private void checkUserEmail(String email) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(EMAIL_ALREADY_EXISTS);
        }
    }
}
