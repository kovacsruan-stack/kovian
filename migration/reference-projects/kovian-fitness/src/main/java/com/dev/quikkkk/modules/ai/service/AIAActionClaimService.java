package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.exception.BusinessException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class AIAActionClaimService {
    private final NamedParameterJdbcTemplate jdbc;

    public AIAActionClaimService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void claim(String clientId, String actionId) {
        int claimed = jdbc.update("""
            UPDATE ai_action_registry
            SET status='EXECUTING',
                executing_date=CURRENT_TIMESTAMP,
                error_message=NULL
            WHERE id=:id
              AND client_id=:client
              AND status='PREVIEW'
            """,
            Map.of("id", actionId, "client", clientId)
        );
        if (claimed != 1) {
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
        }
    }
}
