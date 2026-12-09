package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.core.utils.PaginationUtils;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.auth.service.ISessionLockService;
import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.membership.enums.MembershipStatus;
import com.dev.quikkkk.modules.membership.enums.MembershipType;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.notification.dto.request.CreateNotificationRequest;
import com.dev.quikkkk.modules.notification.enums.NotificationPriority;
import com.dev.quikkkk.modules.notification.enums.NotificationType;
import com.dev.quikkkk.modules.notification.service.INotificationService;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.dev.quikkkk.modules.workout.dto.request.CheckInTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.request.CreateTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.response.CheckInResponse;
import com.dev.quikkkk.modules.workout.dto.response.TrainingSessionResponse;
import com.dev.quikkkk.modules.workout.dto.response.TrainerAvailabilitySlotResponse;
import com.dev.quikkkk.modules.workout.entity.Attendance;
import com.dev.quikkkk.modules.workout.entity.SessionWaitlist;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.modules.workout.enums.TrainingStatus;
import com.dev.quikkkk.modules.workout.enums.WaitlistStatus;
import com.dev.quikkkk.modules.workout.mapper.TrainingSessionMapper;
import com.dev.quikkkk.modules.workout.repository.IAttendanceRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.modules.workout.repository.IWaitlistRepository;
import com.dev.quikkkk.modules.workout.service.IReplacementCreditService;
import com.dev.quikkkk.modules.workout.service.ITrainingSessionService;
import com.dev.quikkkk.modules.workout.validator.TrainingSessionValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.BOOKING_CANNOT_BE_CANCELLED;
import static com.dev.quikkkk.core.enums.ErrorCode.BOOKING_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.NO_ACTIVE_MEMBERSHIP;
import static com.dev.quikkkk.core.enums.ErrorCode.SESSION_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.VISITS_LIMIT_REACHED;

@Service
@RequiredArgsConstructor
@Slf4j
public class TrainingSessionServiceImpl implements ITrainingSessionService {
    private static final ZoneId CALENDAR_ZONE = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter ICS_DATE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");

    private final ITrainingSessionRepository trainingSessionRepository;
    private final ITrainerProfileRepository trainerProfileRepository;
    private final IClientProfileRepository clientProfileRepository;
    private final IAttendanceRepository attendanceRepository;
    private final IMembershipRepository membershipRepository;
    private final IWaitlistRepository waitlistRepository;
    private final INotificationService notificationService;
    private final IReplacementCreditService replacementCreditService;
    private final TrainingSessionMapper trainingSessionMapper;
    private final MessageMapper messageMapper;
    private final ISessionLockService sessionLockService;
    private final ClientProfileUtils clientProfileUtils;
    private final TrainingSessionValidator sessionValidator;

    @Override @Transactional @CacheEvict(value = "trainingSessions", allEntries = true)
    public TrainingSessionResponse createSession(CreateTrainingSessionRequest request) {
        TrainerProfile trainer = getCurrentTrainer();
        sessionValidator.validateTrainerIsActive(trainer);
        sessionValidator.validateSessionCreationRequest(request);
        sessionValidator.validateTrainerSessionOverlap(trainer, request);
        TrainingSession session = trainingSessionMapper.toEntity(request, trainer);
        trainingSessionRepository.save(session);
        return trainingSessionMapper.toResponse(session);
    }

    @Override @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'sessions:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId() + ':' + (T(com.dev.quikkkk.core.utils.SecurityUtils).isAdmin() ? 'ADMIN' : (T(com.dev.quikkkk.core.utils.SecurityUtils).isTrainer() ? 'TRAINER' : 'CLIENT')) + ':' + #page + ':' + #size + ':' + (#search != null ? #search : 'all')")
    public PageResponse<TrainingSessionResponse> getTrainingSessions(int page, int size, String search) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "startTime");
        Page<TrainingSession> sessionPage;
        if (SecurityUtils.isAdmin()) {
            sessionPage = trainingSessionRepository.findAllWithOptionalSearch(search, pageable);
        } else if (SecurityUtils.isTrainer()) {
            sessionPage = trainingSessionRepository.findAllByTrainerWithOptionalSearch(
                    getCurrentTrainer().getId(), search, pageable);
        } else {
            sessionPage = trainingSessionRepository.findScheduledWithOptionalSearch(search, pageable);
        }
        return PaginationUtils.toPageResponse(sessionPage, trainingSessionMapper::toResponse);
    }

    @Override @Transactional @Caching(evict = {@CacheEvict(value = "trainingSessions", allEntries = true), @CacheEvict(value = "lists", allEntries = true)})
    public TrainingSessionResponse updateSession(String sessionId, UpdateTrainingSessionRequest request) {
        TrainerProfile trainer = getCurrentTrainer(); TrainingSession session = getSession(sessionId);
        sessionValidator.validateTrainerOwnership(session, trainer); sessionValidator.validateSessionIsEditable(session);
        sessionValidator.validateSessionUpdate(session, request);
        sessionValidator.validatePersonalTrainingParticipants(session, request); trainingSessionMapper.updateSession(session, request);
        trainingSessionRepository.save(session); return trainingSessionMapper.toResponse(session);
    }

    @Override @Transactional @Caching(evict = {@CacheEvict(value = "trainingSessions", allEntries = true), @CacheEvict(value = "lists", allEntries = true)})
    public MessageResponse cancelSession(String sessionId) {
        return sessionLockService.executeWithLock(sessionId, () -> {
            TrainerProfile trainer = getCurrentTrainer();
            TrainingSession session = trainingSessionRepository.findByIdWithPessimisticLock(sessionId).orElseThrow(() -> new BusinessException(SESSION_NOT_FOUND));
            sessionValidator.validateTrainerOwnership(session, trainer);
            if (session.getStatus() != TrainingStatus.SCHEDULED) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.SESSION_ALREADY_FINISHED);
            List<ClientProfile> bookedClients = List.copyOf(session.getClients()); session.setStatus(TrainingStatus.CANCELLED); trainingSessionRepository.save(session);
            for (ClientProfile client : bookedClients) {
                replacementCreditService.grantCredit(client.getId(), session.getId(), "SESSION_CANCELLED");
                try { notificationService.sendNotification(CreateNotificationRequest.builder().recipientId(client.getUser().getId()).type(NotificationType.SESSION_CANCELLED).priority(NotificationPriority.HIGH).title("SessÃ£o cancelada").message("A sessÃ£o foi cancelada pelo treinador. Um crÃ©dito de reposiÃ§Ã£o foi disponibilizado para vocÃª.").actionUrl("/agenda").referenceId(session.getId()).referenceType("TRAINING_SESSION").build()); }
                catch (RuntimeException ex) { log.warn("Could not notify client {} about cancelled session {}", client.getId(), session.getId(), ex); }
            }
            return messageMapper.message("Training session cancelled successfully");
        });
    }

    @Override @Transactional(isolation = Isolation.READ_COMMITTED) @Caching(evict = {@CacheEvict(value = "trainingSessions", key = "#sessionId"), @CacheEvict(value = "lists", allEntries = true)})
    public MessageResponse joinToSession(String sessionId) {
        return sessionLockService.executeWithLock(sessionId, () -> {
            TrainingSession session = trainingSessionRepository.findByIdWithPessimisticLock(sessionId).orElseThrow(() -> new BusinessException(SESSION_NOT_FOUND));
            sessionValidator.validateSessionJoinAvailability(session); ClientProfile client = clientProfileUtils.getCurrentClientProfile();
            sessionValidator.ensureClientNotAlreadyJoined(session, client); Membership membership = getActiveMembership(client);
            sessionValidator.validateMembershipForSession(membership, session); session.getClients().add(client); trainingSessionRepository.save(session);
            try { notificationService.sendNotification(CreateNotificationRequest.builder()
                    .recipientId(client.getUser().getId()).type(NotificationType.SESSION_REMINDER)
                    .priority(NotificationPriority.NORMAL).title("Reserva confirmada")
                    .message("Sua reserva para a sessÃ£o foi confirmada.")
                    .actionUrl("/agenda").referenceId(session.getId()).referenceType("TRAINING_SESSION").build()); }
            catch (RuntimeException ex) { log.warn("Could not notify client {} about booking {}", client.getId(), session.getId(), ex); }
            return messageMapper.message("Successfully joined training session");
        });
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @Caching(evict = {@CacheEvict(value = "trainingSessions", allEntries = true), @CacheEvict(value = "lists", allEntries = true)})
    public MessageResponse rescheduleBooking(String sessionId, com.dev.quikkkk.modules.workout.dto.request.RescheduleTrainingSessionRequest request) {
        if (sessionId.equals(request.targetSessionId())) throw new BusinessException(BOOKING_CANNOT_BE_CANCELLED);
        List<String> ids = java.util.stream.Stream.of(sessionId, request.targetSessionId()).sorted().toList();
        TrainingSession first = trainingSessionRepository.findByIdWithPessimisticLock(ids.get(0)).orElseThrow(() -> new BusinessException(SESSION_NOT_FOUND));
        TrainingSession second = trainingSessionRepository.findByIdWithPessimisticLock(ids.get(1)).orElseThrow(() -> new BusinessException(SESSION_NOT_FOUND));
        TrainingSession current = first.getId().equals(sessionId) ? first : second;
        TrainingSession target = first.getId().equals(sessionId) ? second : first;
        ClientProfile client = clientProfileUtils.getCurrentClientProfile();
        if (current.getStatus() != TrainingStatus.SCHEDULED || !current.getStartTime().isAfter(LocalDateTime.now()) || !current.getClients().removeIf(c -> c.getId().equals(client.getId()))) throw new BusinessException(BOOKING_CANNOT_BE_CANCELLED);
        sessionValidator.validateSessionJoinAvailability(target); sessionValidator.ensureClientNotAlreadyJoined(target, client);
        Membership membership = getActiveMembership(client); sessionValidator.validateMembershipForSession(membership, target);
        target.getClients().add(client); trainingSessionRepository.save(current); trainingSessionRepository.save(target); promoteNextWaitlistedClient(current);
        try { notificationService.sendNotification(CreateNotificationRequest.builder().recipientId(client.getUser().getId()).type(NotificationType.SESSION_REMINDER).priority(NotificationPriority.NORMAL).title("SessÃ£o remarcada").message("Sua reserva foi remarcada para uma nova sessÃ£o.").actionUrl("/agenda").referenceId(target.getId()).referenceType("TRAINING_SESSION").build()); } catch (RuntimeException ex) { log.warn("Could not notify client {} about reschedule", client.getId(), ex); }
        return messageMapper.message("Booking rescheduled successfully");
    }

    @Override @Transactional(isolation = Isolation.READ_COMMITTED) @Caching(evict = {@CacheEvict(value = "trainingSessions", key = "#sessionId"), @CacheEvict(value = "lists", allEntries = true)})
    public MessageResponse cancelBooking(String sessionId) {
        return sessionLockService.executeWithLock(sessionId, () -> {
            TrainingSession session = trainingSessionRepository.findByIdWithPessimisticLock(sessionId).orElseThrow(() -> new BusinessException(SESSION_NOT_FOUND));
            ClientProfile client = clientProfileUtils.getCurrentClientProfile();
            if (session.getStatus() != TrainingStatus.SCHEDULED || !session.getStartTime().isAfter(LocalDateTime.now())) throw new BusinessException(BOOKING_CANNOT_BE_CANCELLED);
            if (attendanceRepository.existsByClientIdAndSessionId(client.getId(), sessionId)) throw new BusinessException(BOOKING_CANNOT_BE_CANCELLED);
            boolean removed = session.getClients().removeIf(item -> item.getId().equals(client.getId())); if (!removed) throw new BusinessException(BOOKING_NOT_FOUND);
            trainingSessionRepository.save(session); promoteNextWaitlistedClient(session); return messageMapper.message("Booking cancelled successfully");
        });
    }

    private void promoteNextWaitlistedClient(TrainingSession session) {
        SessionWaitlist next = waitlistRepository.findBySessionIdAndStatusOrderByPositionAsc(session.getId(), WaitlistStatus.WAITING).stream().findFirst().orElse(null); if (next == null) return;
        int promotedPosition = next.getPosition(); next.setPosition(0); next.setStatus(WaitlistStatus.PROMOTED); waitlistRepository.save(next);
        List<SessionWaitlist> remaining = waitlistRepository.findBySessionIdAndStatusAndPositionGreaterThanOrderByPositionAsc(session.getId(), WaitlistStatus.WAITING, promotedPosition);
        for (SessionWaitlist entry : remaining) entry.setPosition(entry.getPosition() - 1); waitlistRepository.saveAll(remaining);
        ClientProfile promotedClient = next.getClient(); session.getClients().add(promotedClient); trainingSessionRepository.save(session);
        try { notificationService.sendNotification(CreateNotificationRequest.builder().recipientId(promotedClient.getUser().getId()).type(NotificationType.SESSION_REMINDER).priority(NotificationPriority.HIGH).title("Sua vaga foi liberada").message("Uma vaga ficou disponÃ­vel na sessÃ£o e sua reserva foi confirmada automaticamente.").actionUrl("/agenda").referenceId(session.getId()).referenceType("TRAINING_SESSION").build()); }
        catch (RuntimeException ex) { log.warn("Could not notify promoted client {} for session {}", promotedClient.getId(), session.getId(), ex); }
    }

    @Override @Transactional
    public CheckInResponse checkIn(String sessionId, CheckInTrainingSessionRequest request) {
        return sessionLockService.executeWithLock(sessionId, () -> checkInLocked(sessionId, request));
    }

    private CheckInResponse checkInLocked(String sessionId, CheckInTrainingSessionRequest request) {
        LocalDateTime now = LocalDateTime.now(); TrainerProfile trainer = getCurrentTrainer(); TrainingSession session = trainingSessionRepository.findByIdWithPessimisticLock(sessionId).orElseThrow(() -> new BusinessException(SESSION_NOT_FOUND));
        sessionValidator.validateTrainerOwnership(session, trainer); sessionValidator.validateSessionForCheckIn(session, now); ClientProfile client = getClient(request.getClientId());
        sessionValidator.ensureClientJoinedSession(session, client); sessionValidator.ensureClientNotCheckedIn(client, sessionId); Membership membership = getActiveMembership(client);
        processMembershipCheckIn(membership, now); Attendance attendance = createAttendance(trainer, client, session, now); attendanceRepository.save(attendance);
        return CheckInResponse.builder().success(true).sessionId(session.getId()).clientId(client.getId()).checkInTime(now).message("Client successfully checked in. Visits left: " + buildVisitsInfo(membership)).build();
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<TrainerAvailabilitySlotResponse> getTrainerAvailabilitySlots(
            LocalDateTime startInclusive, LocalDateTime endInclusive, int slotMinutes, int dayStartHour, int dayEndHour) {
        if (slotMinutes < 15 || slotMinutes > 240 || slotMinutes % 15 != 0) throw new IllegalArgumentException("slotMinutes must be between 15 and 240 and divisible by 15");
        if (dayStartHour < 0 || dayStartHour > 23 || dayEndHour < 1 || dayEndHour > 24 || dayEndHour <= dayStartHour) throw new IllegalArgumentException("Invalid daily availability window");
        LocalDateTime start = startInclusive == null ? LocalDateTime.now().withMinute(0).withSecond(0).withNano(0) : startInclusive;
        LocalDateTime end = endInclusive == null ? start.plusDays(7) : endInclusive;
        if (!end.isAfter(start) || end.isAfter(start.plusDays(31))) throw new IllegalArgumentException("Availability range must be positive and no longer than 31 days");
        TrainerProfile trainer = getCurrentTrainer();
        List<TrainingSession> busySessions = trainingSessionRepository.findTrainerAvailability(trainer.getId(), start, end);
        java.util.List<TrainerAvailabilitySlotResponse> slots = new java.util.ArrayList<>();
        LocalDate day = start.toLocalDate();
        LocalDate lastDay = end.toLocalDate();
        LocalDateTime now = LocalDateTime.now();
        while (!day.isAfter(lastDay)) {
            LocalDateTime cursor = day.atTime(dayStartHour, 0);
            LocalDateTime dayEnd = dayStartHour == 0 && dayEndHour == 24 ? day.plusDays(1).atStartOfDay() : day.atTime(dayEndHour, 0);
            while (cursor.plusMinutes(slotMinutes).compareTo(dayEnd) <= 0) {
                LocalDateTime slotEnd = cursor.plusMinutes(slotMinutes);
                boolean inRange = slotEnd.isAfter(start) && cursor.isBefore(end);
                boolean overlap = false;
                for (var session : busySessions) { if (session.getStartTime().isBefore(slotEnd) && session.getEndTime().isAfter(cursor)) { overlap = true; break; } }
                boolean available = inRange && !overlap && cursor.isAfter(now);
                slots.add(TrainerAvailabilitySlotResponse.builder().startTime(cursor).endTime(slotEnd).available(available)
                        .reason(!inRange ? "OUTSIDE_RANGE" : overlap ? "TRAINER_BUSY" : cursor.isBefore(now) ? "PAST" : "AVAILABLE").build());
                cursor = slotEnd;
            }
            day = day.plusDays(1);
        }
        return slots;
    }
    @Override
    @Transactional(readOnly = true)
    public java.util.List<TrainingSessionResponse> getTrainerAvailability(LocalDateTime startInclusive, LocalDateTime endInclusive) {
        TrainerProfile trainer = getCurrentTrainer();
        LocalDateTime start = startInclusive == null ? LocalDateTime.now() : startInclusive;
        LocalDateTime end = endInclusive == null ? start.plusDays(7) : endInclusive;
        if (!end.isAfter(start) || end.isAfter(start.plusDays(31))) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.INVALID_REQUEST);
        return trainingSessionRepository.findTrainerAvailability(trainer.getId(), start, end).stream().map(trainingSessionMapper::toResponse).toList();
    }

    @Override @Transactional(readOnly = true)
    public String exportCalendar(LocalDateTime startInclusive, LocalDateTime endInclusive) {
        LocalDateTime start = startInclusive == null ? LocalDateTime.now().minusDays(1) : startInclusive;
        LocalDateTime end = endInclusive == null ? LocalDateTime.now().plusDays(90) : endInclusive;
        if (!end.isAfter(start) || end.isAfter(start.plusDays(366))) throw new IllegalArgumentException("Calendar range must be positive and no longer than 366 days");
        List<TrainingSession> sessions;
        if (SecurityUtils.isAdmin()) sessions = trainingSessionRepository.findCalendarSessionsForAdmin(start, end);
        else if (SecurityUtils.isTrainer()) sessions = trainingSessionRepository.findCalendarSessionsForTrainer(getCurrentTrainer().getId(), start, end);
        else sessions = trainingSessionRepository.findCalendarSessionsForClient(clientProfileUtils.getCurrentClientProfile().getId(), start, end);

        StringBuilder ics = new StringBuilder("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//FitHub//Training Calendar//PT-BR\r\nCALSCALE:GREGORIAN\r\nMETHOD:PUBLISH\r\nX-WR-CALNAME:FitHub\r\nX-WR-TIMEZONE:America/Sao_Paulo\r\n");
        for (TrainingSession session : sessions) {
            String firstName = session.getTrainer() == null ? null : session.getTrainer().getFirstname();
            String lastName = session.getTrainer() == null ? null : session.getTrainer().getLastname();
            String trainerName = java.util.stream.Stream.of(firstName, lastName).filter(java.util.Objects::nonNull).map(String::trim).filter(s -> !s.isBlank()).reduce((a, b) -> a + " " + b).orElse("");
            String summary = "Treino " + session.getType().name() + (trainerName.isBlank() ? "" : " - " + trainerName);
            ics.append("BEGIN:VEVENT\r\nUID:").append(escapeIcs(session.getId())).append("@fithub\r\n")
                    .append("DTSTAMP:").append(formatCalendarDateTime(LocalDateTime.now())).append("\r\n")
                    .append("DTSTART;TZID=America/Sao_Paulo:").append(formatCalendarDateTime(session.getStartTime())).append("\r\n")
                    .append("DTEND;TZID=America/Sao_Paulo:").append(formatCalendarDateTime(session.getEndTime())).append("\r\n")
                    .append("SUMMARY:").append(escapeIcs(summary)).append("\r\nSTATUS:").append(session.getStatus() == TrainingStatus.CANCELLED ? "CANCELLED" : "CONFIRMED").append("\r\nDESCRIPTION:").append(escapeIcs("FitHub - sessÃ£o de treino")).append("\r\nEND:VEVENT\r\n");
        }
        return ics.append("END:VCALENDAR\r\n").toString();
    }

    private String formatCalendarDateTime(LocalDateTime value) { return value.atZone(CALENDAR_ZONE).format(ICS_DATE_TIME); }
    private String escapeIcs(String value) { return value == null ? "" : value.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r\n", "\\n").replace("\n", "\\n").replace("\r", "\\n"); }

    private Membership getActiveMembership(ClientProfile client) { Membership membership = membershipRepository.findMembershipByClientIdAndStatus(client.getId(), MembershipStatus.ACTIVE).orElseThrow(() -> new BusinessException(NO_ACTIVE_MEMBERSHIP)); sessionValidator.validateMembershipStatus(membership); return membership; }
    private void processMembershipCheckIn(Membership membership, LocalDateTime now) { if (membership.getType() == MembershipType.VISITS) { int updatedRows = membershipRepository.decrementVisits(membership.getId()); if (updatedRows == 0) throw new BusinessException(VISITS_LIMIT_REACHED); if (membership.getVisitsLeft() != null) membership.setVisitsLeft(membershipRepository.findVisitsLeftById(membership.getId()).orElse(0)); return; } sessionValidator.validateMembershipExpiration(membership, now); }
    private Attendance createAttendance(TrainerProfile trainer, ClientProfile client, TrainingSession session, LocalDateTime now) { return Attendance.builder().client(client).session(session).checkInTime(now).createdBy(trainer.getId()).build(); }
    private TrainerProfile getCurrentTrainer() { return trainerProfileRepository.findTrainerProfileByUserId(SecurityUtils.getCurrentUserId()).orElseThrow(() -> new BusinessException(TRAINER_PROFILE_NOT_FOUND)); }
    private TrainingSession getSession(String sessionId) { return trainingSessionRepository.findById(sessionId).orElseThrow(() -> new BusinessException(SESSION_NOT_FOUND)); }
    private ClientProfile getClient(String clientId) { return clientProfileRepository.findById(clientId).orElseThrow(() -> new BusinessException(CLIENT_PROFILE_NOT_FOUND)); }
    private String buildVisitsInfo(Membership membership) { if (membership.getType() != MembershipType.VISITS) return "unlimited"; if (membership.getVisitsLeft() == null) return "0"; return String.valueOf(membership.getVisitsLeft()); }
}
