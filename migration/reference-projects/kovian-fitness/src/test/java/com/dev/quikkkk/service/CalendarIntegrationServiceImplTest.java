package com.dev.quikkkk.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.calendar.enums.CalendarProvider;
import com.dev.quikkkk.modules.calendar.repository.ICalendarEventLinkRepository;
import com.dev.quikkkk.modules.calendar.repository.ICalendarIntegrationRepository;
import com.dev.quikkkk.modules.calendar.service.CalendarIntegrationServiceImpl;
import com.dev.quikkkk.modules.calendar.service.CalendarTokenCrypto;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class CalendarIntegrationServiceImplTest {
    private static final String SECRET = "calendar-state-test-secret-with-at-least-32-chars";
    private CalendarIntegrationServiceImpl service;

    @BeforeEach
    void setUp() throws Exception {
        service = new CalendarIntegrationServiceImpl(
                mock(ICalendarIntegrationRepository.class),
                mock(ICalendarEventLinkRepository.class),
                mock(IUserRepository.class),
                mock(ITrainingSessionRepository.class),
                new CalendarTokenCrypto(SECRET, "test"),
                new SimpleMeterRegistry());
        Field stateSecret = CalendarIntegrationServiceImpl.class.getDeclaredField("stateSecret");
        stateSecret.setAccessible(true);
        stateSecret.set(service, SECRET);
    }

    @Test
    void signedStateRoundTripReturnsUserId() throws Exception {
        String state = invokeString("signState", "user-123", CalendarProvider.GOOGLE);

        String userId = invokeString("verifyState", state, CalendarProvider.GOOGLE);

        assertThat(userId).isEqualTo("user-123");
    }

    @Test
    void signedStateCannotBeReusedForAnotherProvider() throws Exception {
        String state = invokeString("signState", "user-123", CalendarProvider.GOOGLE);

        assertThatThrownBy(() -> invokeString("verifyState", state, CalendarProvider.OUTLOOK))
                .hasCauseInstanceOf(BusinessException.class);
    }

    @Test
    void signedStateRejectsTampering() throws Exception {
        String state = invokeString("signState", "user-123", CalendarProvider.GOOGLE);
        byte[] decoded = Base64.getUrlDecoder().decode(state);
        String payload = new String(decoded, StandardCharsets.UTF_8);
        String tampered = payload.replace("user-123", "user-999");
        String tamperedState = Base64.getUrlEncoder().withoutPadding().encodeToString(tampered.getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> invokeString("verifyState", tamperedState, CalendarProvider.GOOGLE))
                .hasCauseInstanceOf(BusinessException.class);
    }

    @Test
    void signedStateRejectsExpiredPayload() throws Exception {
        String payload = "user-123.GOOGLE.1.expired-id";
        String signature = invokeString("hmac", payload);
        String expiredState = Base64.getUrlEncoder().withoutPadding()
                .encodeToString((payload + "." + signature).getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> invokeString("verifyState", expiredState, CalendarProvider.GOOGLE))
                .hasCauseInstanceOf(BusinessException.class);
    }

    private String invokeString(String methodName, Object... args) throws Exception {
        Class<?>[] types = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) types[i] = args[i].getClass();
        Method method = CalendarIntegrationServiceImpl.class.getDeclaredMethod(methodName, types);
        method.setAccessible(true);
        try {
            return (String) method.invoke(service, args);
        } catch (java.lang.reflect.InvocationTargetException ex) {
            throw ex;
        }
    }
}
