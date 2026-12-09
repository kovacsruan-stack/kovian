package com.dev.quikkkk.modules.calendar.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.calendar.dto.CalendarIntegrationResponse;
import com.dev.quikkkk.modules.calendar.entity.CalendarEventLink;
import com.dev.quikkkk.modules.calendar.entity.CalendarIntegration;
import com.dev.quikkkk.modules.calendar.enums.CalendarProvider;
import com.dev.quikkkk.modules.calendar.repository.ICalendarEventLinkRepository;
import com.dev.quikkkk.modules.calendar.repository.ICalendarIntegrationRepository;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.modules.workout.enums.TrainingStatus;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

import static com.dev.quikkkk.core.enums.ErrorCode.CALENDAR_INTEGRATION_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.CALENDAR_OAUTH_STATE_INVALID;
import static com.dev.quikkkk.core.enums.ErrorCode.CALENDAR_PROVIDER_NOT_CONFIGURED;
import static com.dev.quikkkk.core.enums.ErrorCode.CALENDAR_SYNC_FAILED;

@Service
public class CalendarIntegrationServiceImpl implements ICalendarIntegrationService {
    private static final String ZONE = "America/Sao_Paulo";
    private final ICalendarIntegrationRepository integrationRepository;
    private final ICalendarEventLinkRepository eventLinkRepository;
    private final IUserRepository userRepository;
    private final ITrainingSessionRepository sessionRepository;
    private final CalendarTokenCrypto crypto;
    private final MeterRegistry meterRegistry;
    private final RestClient restClient = RestClient.builder().build();
    private final RedisTemplate<String, Object> redisTemplate;
    private final ConcurrentMap<String, Long> localOAuthStates = new ConcurrentHashMap<>();

    @Value("${app.frontend.url}") private String frontendUrl;
    @Value("${app.calendar.oauth-state-secret:}") private String stateSecret;
    @Value("${app.calendar.google.client-id:}") private String googleClientId;
    @Value("${app.calendar.google.client-secret:}") private String googleClientSecret;
    @Value("${app.calendar.google.redirect-uri:}") private String googleRedirectUri;
    @Value("${app.calendar.outlook.client-id:}") private String outlookClientId;
    @Value("${app.calendar.outlook.client-secret:}") private String outlookClientSecret;
    @Value("${app.calendar.outlook.redirect-uri:}") private String outlookRedirectUri;

    public CalendarIntegrationServiceImpl(ICalendarIntegrationRepository integrationRepository,
                                          ICalendarEventLinkRepository eventLinkRepository,
                                          IUserRepository userRepository,
                                          ITrainingSessionRepository sessionRepository,
                                          CalendarTokenCrypto crypto,
                                          MeterRegistry meterRegistry) {
        this(integrationRepository, eventLinkRepository, userRepository, sessionRepository, crypto, meterRegistry, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public CalendarIntegrationServiceImpl(ICalendarIntegrationRepository integrationRepository,
                                          ICalendarEventLinkRepository eventLinkRepository,
                                          IUserRepository userRepository,
                                          ITrainingSessionRepository sessionRepository,
                                          CalendarTokenCrypto crypto,
                                          MeterRegistry meterRegistry,
                                          RedisTemplate<String, Object> redisTemplate) {
        this.integrationRepository = integrationRepository;
        this.eventLinkRepository = eventLinkRepository;
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.crypto = crypto;
        this.meterRegistry = meterRegistry;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public String authorizationUrl(CalendarProvider provider) {
        requireConfigured(provider);
        meterRegistry.counter("fithub.calendar.oauth.authorize", "provider", provider.name()).increment();
        String state = signState(SecurityUtils.getCurrentUserId(), provider);
        if (provider == CalendarProvider.GOOGLE) {
            return UriComponentsBuilder.fromUriString("https://accounts.google.com/o/oauth2/v2/auth")
                    .queryParam("client_id", googleClientId).queryParam("redirect_uri", googleRedirectUri)
                    .queryParam("response_type", "code").queryParam("access_type", "offline")
                    .queryParam("prompt", "consent").queryParam("scope", "openid email profile https://www.googleapis.com/auth/calendar.events")
                    .queryParam("state", state).build().toUriString();
        }
        return UriComponentsBuilder.fromUriString("https://login.microsoftonline.com/common/oauth2/v2.0/authorize")
                .queryParam("client_id", outlookClientId).queryParam("redirect_uri", outlookRedirectUri)
                .queryParam("response_type", "code").queryParam("response_mode", "query")
                .queryParam("scope", "openid email offline_access Calendars.ReadWrite").queryParam("state", state).build().toUriString();
    }

    @Override
    @Transactional
    public void handleCallback(CalendarProvider provider, String code, String state) {
        long started = System.nanoTime();
        try {
            String userId = verifyState(state, provider);
            User user = userRepository.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
            Map<String, Object> token = exchangeCode(provider, code);
            String access = stringValue(token.get("access_token"));
            String refresh = stringValue(token.get("refresh_token"));
            if (access == null || refresh == null) throw new BusinessException(CALENDAR_SYNC_FAILED);
            long expiresIn = numberValue(token.get("expires_in"), 3600L);
            String email = resolveAccountEmail(provider, access);
            CalendarIntegration integration = integrationRepository.findByUserIdAndProvider(userId, provider).orElseGet(CalendarIntegration::new);
            integration.setUser(user); integration.setProvider(provider); integration.setEncryptedAccessToken(crypto.encrypt(access));
            integration.setEncryptedRefreshToken(crypto.encrypt(refresh)); integration.setAccessTokenExpiresAt(LocalDateTime.now().plusSeconds(expiresIn));
            integration.setAccountEmail(email); integration.setEnabled(true); integrationRepository.save(integration);
            meterRegistry.counter("fithub.calendar.oauth.callback.success", "provider", provider.name()).increment();
        } catch (RuntimeException ex) {
            meterRegistry.counter("fithub.calendar.oauth.callback.failure", "provider", provider.name()).increment();
            throw ex;
        } finally {
            meterRegistry.timer("fithub.calendar.oauth.callback.duration", "provider", provider.name()).record(System.nanoTime() - started, TimeUnit.NANOSECONDS);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<CalendarIntegrationResponse> getMyIntegrations() {
        List<CalendarIntegration> integrations = integrationRepository.findAllByUserIdAndEnabledTrue(SecurityUtils.getCurrentUserId());
        List<CalendarIntegrationResponse> result = new ArrayList<>(integrations.size());
        for (CalendarIntegration i : integrations) {
            result.add(CalendarIntegrationResponse.builder().id(i.getId()).provider(i.getProvider()).enabled(i.isEnabled()).accountEmail(i.getAccountEmail()).lastSyncedAt(i.getLastSyncedAt()).build());
        }
        return result;
    }

    @Override
    @Transactional
    public void disconnect(CalendarProvider provider) {
        CalendarIntegration integration = integrationRepository.findByUserIdAndProvider(SecurityUtils.getCurrentUserId(), provider).orElseThrow(() -> new BusinessException(CALENDAR_INTEGRATION_NOT_FOUND));
        integration.setEnabled(false); integrationRepository.save(integration);
        meterRegistry.counter("fithub.calendar.disconnect", "provider", provider.name()).increment();
    }

    @Override
    @Transactional
    public int sync(CalendarProvider provider) {
        long started = System.nanoTime();
        try {
            CalendarIntegration integration = integrationRepository.findByUserIdAndProvider(SecurityUtils.getCurrentUserId(), provider).filter(CalendarIntegration::isEnabled).orElseThrow(() -> new BusinessException(CALENDAR_INTEGRATION_NOT_FOUND));
            String access = validAccessToken(integration);
            UserPrincipal principal = SecurityUtils.currentUser();
            LocalDateTime start = LocalDateTime.now().minusDays(1), end = LocalDateTime.now().plusDays(90);
            List<TrainingSession> sessions;
            if (principal.roles().contains("ADMIN")) sessions = sessionRepository.findCalendarSessionsForAdmin(start, end);
            else if (principal.roles().contains("TRAINER")) sessions = sessionRepository.findCalendarSessionsForTrainer(integration.getUser().getTrainerProfile().getId(), start, end);
            else sessions = sessionRepository.findCalendarSessionsForClient(integration.getUser().getClientProfile().getId(), start, end);

            int changed = 0;
            for (TrainingSession session : sessions) {
                CalendarEventLink link = eventLinkRepository.findByIntegrationIdAndSessionId(integration.getId(), session.getId()).orElse(null);
                if (session.getStatus() == TrainingStatus.CANCELLED) {
                    if (link != null && link.getStatus() != CalendarEventLink.SyncStatus.DELETED) {
                        deleteEvent(provider, access, link.getExternalEventId()); link.setStatus(CalendarEventLink.SyncStatus.DELETED); eventLinkRepository.save(link); changed++;
                    }
                    continue;
                }
                String externalId = link == null ? createEvent(provider, access, session) : updateEvent(provider, access, link.getExternalEventId(), session);
                if (link == null) link = CalendarEventLink.builder().integration(integration).session(session).externalEventId(externalId).status(CalendarEventLink.SyncStatus.SYNCED).build();
                else { link.setStatus(CalendarEventLink.SyncStatus.SYNCED); link.setExternalVersion(null); }
                eventLinkRepository.save(link); changed++;
            }
            integration.setLastSyncedAt(LocalDateTime.now()); integrationRepository.save(integration);
            meterRegistry.counter("fithub.calendar.sync.success", "provider", provider.name()).increment();
            return changed;
        } catch (RuntimeException ex) {
            meterRegistry.counter("fithub.calendar.sync.failure", "provider", provider.name()).increment();
            throw ex;
        } finally {
            meterRegistry.timer("fithub.calendar.sync.duration", "provider", provider.name()).record(System.nanoTime() - started, TimeUnit.NANOSECONDS);
        }
    }

    private void requireConfigured(CalendarProvider provider) {
        boolean ok = provider == CalendarProvider.GOOGLE ? !blank(googleClientId) && !blank(googleClientSecret) && !blank(googleRedirectUri) : !blank(outlookClientId) && !blank(outlookClientSecret) && !blank(outlookRedirectUri);
        if (!ok || blank(stateSecret) || stateSecret.length() < 32) throw new BusinessException(CALENDAR_PROVIDER_NOT_CONFIGURED);
    }

    private Map<String, Object> exchangeCode(CalendarProvider provider, String code) {
        try {
            if (provider == CalendarProvider.GOOGLE) return restClient.post().uri("https://oauth2.googleapis.com/token").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body("code=" + enc(code) + "&client_id=" + enc(googleClientId) + "&client_secret=" + enc(googleClientSecret) + "&redirect_uri=" + enc(googleRedirectUri) + "&grant_type=authorization_code")
                    .retrieve().body(Map.class);
            return restClient.post().uri("https://login.microsoftonline.com/common/oauth2/v2.0/token").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body("code=" + enc(code) + "&client_id=" + enc(outlookClientId) + "&client_secret=" + enc(outlookClientSecret) + "&redirect_uri=" + enc(outlookRedirectUri) + "&grant_type=authorization_code&scope=openid%20email%20offline_access%20Calendars.ReadWrite")
                    .retrieve().body(Map.class);
        } catch (RuntimeException ex) { throw new BusinessException(CALENDAR_SYNC_FAILED); }
    }

    private String validAccessToken(CalendarIntegration i) {
        if (i.getAccessTokenExpiresAt().isAfter(LocalDateTime.now().plusMinutes(1))) return crypto.decrypt(i.getEncryptedAccessToken());
        String refresh = crypto.decrypt(i.getEncryptedRefreshToken());
        try {
            Map<String, Object> token;
            if (i.getProvider() == CalendarProvider.GOOGLE) token = restClient.post().uri("https://oauth2.googleapis.com/token").contentType(MediaType.APPLICATION_FORM_URLENCODED).body("client_id=" + enc(googleClientId) + "&client_secret=" + enc(googleClientSecret) + "&refresh_token=" + enc(refresh) + "&grant_type=refresh_token").retrieve().body(Map.class);
            else token = restClient.post().uri("https://login.microsoftonline.com/common/oauth2/v2.0/token").contentType(MediaType.APPLICATION_FORM_URLENCODED).body("client_id=" + enc(outlookClientId) + "&client_secret=" + enc(outlookClientSecret) + "&refresh_token=" + enc(refresh) + "&grant_type=refresh_token&scope=openid%20email%20offline_access%20Calendars.ReadWrite").retrieve().body(Map.class);
            String access = stringValue(token.get("access_token")); if (access == null) throw new IllegalStateException();
            i.setEncryptedAccessToken(crypto.encrypt(access)); i.setAccessTokenExpiresAt(LocalDateTime.now().plusSeconds(numberValue(token.get("expires_in"), 3600L))); integrationRepository.save(i); return access;
        } catch (RuntimeException ex) { throw new BusinessException(CALENDAR_SYNC_FAILED); }
    }

    private String resolveAccountEmail(CalendarProvider provider, String access) {
        try {
            Map body = provider == CalendarProvider.GOOGLE ? restClient.get().uri("https://openidconnect.googleapis.com/v1/userinfo").header("Authorization", "Bearer " + access).retrieve().body(Map.class) : restClient.get().uri("https://graph.microsoft.com/v1.0/me?$select=mail,userPrincipalName").header("Authorization", "Bearer " + access).retrieve().body(Map.class);
            Object email = body.get("email"); if (email == null) email = body.get("mail"); if (email == null) email = body.get("userPrincipalName"); return email == null ? null : email.toString();
        } catch (RuntimeException ex) { return null; }
    }

    private String createEvent(CalendarProvider provider, String access, TrainingSession s) {
        Map<String, Object> body = eventBody(s);
        if (provider == CalendarProvider.GOOGLE) {
            Map response = restClient.post().uri("https://www.googleapis.com/calendar/v3/calendars/primary/events").header("Authorization", "Bearer " + access).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(Map.class);
            return String.valueOf(response.get("id"));
        }
        Map response = restClient.post().uri("https://graph.microsoft.com/v1.0/me/events").header("Authorization", "Bearer " + access).contentType(MediaType.APPLICATION_JSON).body(outlookEventBody(s)).retrieve().body(Map.class);
        return String.valueOf(response.get("id"));
    }

    private String updateEvent(CalendarProvider provider, String access, String id, TrainingSession s) {
        if (provider == CalendarProvider.GOOGLE) restClient.patch().uri("https://www.googleapis.com/calendar/v3/calendars/primary/events/{id}", id).header("Authorization", "Bearer " + access).contentType(MediaType.APPLICATION_JSON).body(eventBody(s)).retrieve().toBodilessEntity();
        else restClient.patch().uri("https://graph.microsoft.com/v1.0/me/events/{id}", id).header("Authorization", "Bearer " + access).contentType(MediaType.APPLICATION_JSON).body(outlookEventBody(s)).retrieve().toBodilessEntity();
        return id;
    }

    private void deleteEvent(CalendarProvider provider, String access, String id) {
        try { String url = provider == CalendarProvider.GOOGLE ? "https://www.googleapis.com/calendar/v3/calendars/primary/events/" + id : "https://graph.microsoft.com/v1.0/me/events/" + id; restClient.delete().uri(url).header("Authorization", "Bearer " + access).retrieve().toBodilessEntity(); }
        catch (RuntimeException ex) { String message = ex.getMessage(); if (message == null || !message.contains("404")) throw new BusinessException(CALENDAR_SYNC_FAILED); }
    }

    private Map<String, Object> eventBody(TrainingSession s) {
        Map<String, Object> body = new HashMap<>(); body.put("summary", "FitHub - Treino " + s.getType().name()); body.put("description", "Sessão gerenciada pelo FitHub");
        body.put("start", Map.of("dateTime", s.getStartTime().atOffset(ZoneOffset.of("-03:00")).toString(), "timeZone", ZONE));
        body.put("end", Map.of("dateTime", s.getEndTime().atOffset(ZoneOffset.of("-03:00")).toString(), "timeZone", ZONE)); return body;
    }

    private Map<String, Object> outlookEventBody(TrainingSession s) {
        Map<String, Object> body = new HashMap<>(); body.put("subject", "FitHub - Treino " + s.getType().name()); body.put("body", Map.of("contentType", "Text", "content", "Sessão gerenciada pelo FitHub"));
        body.put("start", Map.of("dateTime", s.getStartTime().toString(), "timeZone", ZONE)); body.put("end", Map.of("dateTime", s.getEndTime().toString(), "timeZone", ZONE)); return body;
    }

    private String signState(String userId, CalendarProvider provider) {
        String nonce = UUID.randomUUID().toString();
        String payload = userId + "." + provider.name() + "." + (System.currentTimeMillis() / 1000 + 600) + "." + nonce;
        final String stateKey = oauthStateKey(nonce);
        if (redisTemplate != null) {
            redisTemplate.opsForValue().set(stateKey, "1", java.time.Duration.ofMinutes(10));
        } else {
            localOAuthStates.put(stateKey, System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(10));
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString((payload + "." + hmac(payload)).getBytes(StandardCharsets.UTF_8));
    }
    private String verifyState(String state, CalendarProvider provider) {
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(state), StandardCharsets.UTF_8);
            String[] p = decoded.split("\\.", 5);
            if (p.length != 5 || !p[1].equals(provider.name()) || Long.parseLong(p[2]) < System.currentTimeMillis() / 1000 || !hmac(p[0] + "." + p[1] + "." + p[2] + "." + p[3]).equals(p[4])) throw new BusinessException(CALENDAR_OAUTH_STATE_INVALID);
            final String stateKey = oauthStateKey(p[3]);
            final boolean consumed;
            if (redisTemplate != null) {
                consumed = redisTemplate.opsForValue().getAndDelete(stateKey) != null;
            } else {
                final Long expiresAt = localOAuthStates.remove(stateKey);
                consumed = expiresAt != null && expiresAt >= System.currentTimeMillis();
            }
            if (!consumed) throw new BusinessException(CALENDAR_OAUTH_STATE_INVALID);
            return p[0];
        } catch (BusinessException ex) { throw ex; } catch (Exception ex) { throw new BusinessException(CALENDAR_OAUTH_STATE_INVALID); }
    }
    private String oauthStateKey(String nonce) { return "calendar:oauth:state:" + nonce; }

    private String hmac(String payload) {
        try { Mac mac = Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(stateSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256")); return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception ex) { throw new BusinessException(CALENDAR_OAUTH_STATE_INVALID); }
    }
    private static boolean blank(String value) { return value == null || value.isBlank(); }
    private static String enc(String value) { return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8); }
    private static String stringValue(Object value) { return value == null ? null : value.toString(); }
    private static long numberValue(Object value, long fallback) { return value instanceof Number ? ((Number)value).longValue() : fallback; }
}
