package com.dev.quikkkk.modules.auth.service.impl;

import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import com.dev.quikkkk.modules.auth.entity.VerificationToken;
import com.dev.quikkkk.modules.auth.enums.TokenType;
import com.dev.quikkkk.modules.auth.mapper.VerificationTokenMapper;
import com.dev.quikkkk.modules.auth.repository.IVerificationTokenRepository;
import com.dev.quikkkk.modules.auth.service.IVerificationTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class VerificationTokenServiceImpl implements IVerificationTokenService {
    private final IVerificationTokenRepository verificationTokenRepository;
    private final VerificationTokenMapper verificationTokenMapper;
    private final IUserRepository userRepository;

    @Override
    @Transactional
    public String createVerificationCode(TokenType type, String userId) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new com.dev.quikkkk.core.exception.BusinessException(com.dev.quikkkk.core.enums.ErrorCode.USER_NOT_FOUND));
        String token = UUID.randomUUID().toString();

        verificationTokenRepository.invalidateAllByUserAndType(user, type);

        VerificationToken verificationToken = verificationTokenMapper.toToken(token, user, type);
        verificationTokenRepository.save(verificationToken);

        return token;
    }
}
