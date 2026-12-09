package com.dev.quikkkk.modules.ai.service;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AIAActionClaimServiceTest {
 @Test void claimMovesPreviewToExecuting(){
  NamedParameterJdbcTemplate jdbc=mock(NamedParameterJdbcTemplate.class);
  when(jdbc.update(any(String.class),any(Map.class))).thenReturn(1);
  assertThatCode(()->new AIAActionClaimService(jdbc).claim("client","action")).doesNotThrowAnyException();
 }
 @Test void claimRejectsAlreadyClaimedAction(){
  NamedParameterJdbcTemplate jdbc=mock(NamedParameterJdbcTemplate.class);
  when(jdbc.update(any(String.class),any(Map.class))).thenReturn(0);
  assertThatThrownBy(()->new AIAActionClaimService(jdbc).claim("client","action")).isInstanceOf(RuntimeException.class);
 }
}
