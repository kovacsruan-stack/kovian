package com.dev.quikkkk.core.idempotency;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ApiIdempotencyConcurrencyContractTest {

    @Test
    void concurrentClaimsAreDesignedAroundSingleAtomicDatabaseMutation() throws Exception {
        var jdbc = mock(NamedParameterJdbcTemplate.class);
        var gate = new CountDownLatch(2);
        var first = new AtomicInteger();

        when(jdbc.update(anyString(), any(org.springframework.jdbc.core.namedparam.MapSqlParameterSource.class))).thenAnswer(invocation -> {
            gate.countDown();
            gate.await(2, TimeUnit.SECONDS);
            return first.getAndIncrement() == 0 ? 1 : 0;
        });

        when(jdbc.query(anyString(), any(org.springframework.jdbc.core.namedparam.MapSqlParameterSource.class), any(org.springframework.jdbc.core.RowMapper.class)))
            .thenReturn(List.<String[]>of(new String[]{"POST", "/api/v1/test", "IN_PROGRESS"}));

        var service = new ApiIdempotencyService(jdbc);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var a = executor.submit(() -> service.claim(
                "same-key", "user:42", "POST", "/api/v1/test", Duration.ofHours(24)));
            var b = executor.submit(() -> service.claim(
                "same-key", "user:42", "POST", "/api/v1/test", Duration.ofHours(24)));

            var claims = List.of(a.get(3, TimeUnit.SECONDS), b.get(3, TimeUnit.SECONDS));
            assertThat(claims).contains(ApiIdempotencyService.Claim.ACQUIRED);
            assertThat(claims).contains(ApiIdempotencyService.Claim.CONFLICT);
        }
    }
}
