package com.dev.quikkkk.modules.dashboard.service.impl;

import com.dev.quikkkk.modules.workout.dto.response.AttendanceStatsResponse;
import com.dev.quikkkk.modules.user.dto.response.ClientAnalyticsResponse;
import com.dev.quikkkk.modules.dashboard.dto.DashboardAnalyticsResponse;
import com.dev.quikkkk.modules.dashboard.dto.PopularSessionResponse;
import com.dev.quikkkk.modules.membership.dto.response.RevenueStatsResponse;
import com.dev.quikkkk.modules.user.dto.response.TrainerAnalyticsResponse;
import com.dev.quikkkk.modules.user.dto.response.TrainerAttendanceMetrics;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.dashboard.mapper.DashboardMapper;
import com.dev.quikkkk.modules.workout.repository.IAttendanceRepository;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.membership.repository.IPaymentRepository;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.modules.dashboard.service.IDashboardService;
import com.dev.quikkkk.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.VALIDATION_ERROR;

@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardServiceImpl implements IDashboardService {
    private static final long MAX_ANALYTICS_RANGE_DAYS = 366;

    private final DashboardMapper dashboardMapper;
    private final IClientProfileRepository clientProfileRepository;
    private final ITrainerProfileRepository trainerProfileRepository;
    private final ITrainingSessionRepository trainingSessionRepository;
    private final IMembershipRepository membershipRepository;
    private final IPaymentRepository paymentRepository;
    private final IAttendanceRepository attendanceRepository;

    @Override
    @Transactional(readOnly = true)
    public DashboardAnalyticsResponse getDashboardAnalytics() {
        Integer activeClients = clientProfileRepository.findAllActiveClients();
        Integer activeMemberships = membershipRepository.findAllActiveMemberships();
        BigDecimal revenue = paymentRepository.findPaymentsWhereStatusPaid();
        if (revenue == null) revenue = BigDecimal.ZERO;

        LocalDate today = LocalDate.now();
        Integer todayCheckIns = attendanceRepository.countAttendanceByToday(
                today.atStartOfDay(),
                today.plusDays(1).atStartOfDay()
        );
        List<PopularSessionResponse> popularSessions = attendanceRepository
                .findTopSessions(PageRequest.of(0, 5))
                .getContent();

        return dashboardMapper.dashboardToResponse(activeClients, activeMemberships, revenue, todayCheckIns, popularSessions);
    }

    @Override
    @Transactional(readOnly = true)
    public TrainerAnalyticsResponse trainerAnalyticsById(String trainerId) {
        TrainerProfile trainer = trainerProfileRepository.findTrainerProfileById(trainerId)
                .orElseThrow(() -> new BusinessException(TRAINER_PROFILE_NOT_FOUND));
        return dashboardMapper.trainerAnalyticsToResponse(trainer, calculateTrainerAttendanceMetrics(trainer.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public TrainerAnalyticsResponse trainerAnalytics() {
        String userId = SecurityUtils.getCurrentUserId();
        TrainerProfile trainer = trainerProfileRepository.findTrainerProfileByUserId(userId)
                .orElseThrow(() -> new BusinessException(TRAINER_PROFILE_NOT_FOUND));
        return dashboardMapper.trainerAnalyticsToResponse(trainer, calculateTrainerAttendanceMetrics(trainer.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public ClientAnalyticsResponse clientAnalyticsById(String clientId) {
        ClientProfile client = clientProfileRepository.findById(clientId)
                .orElseThrow(() -> new BusinessException(CLIENT_PROFILE_NOT_FOUND));
        return dashboardMapper.clientAnalyticsResponse(
                client,
                attendanceRepository.countTotalVisitsByClient(clientId),
                calculateMissedSessions(clientId),
                attendanceRepository.findLastVisitByClient(clientId)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceStatsResponse> getAttendanceStats(LocalDate from, LocalDate to) {
        validateAnalyticsRange(from, to);
        return attendanceRepository.findAttendanceStatsByDateRange(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }

    @Override
    @Transactional(readOnly = true)
    public List<RevenueStatsResponse> getRevenueStats(LocalDate from, LocalDate to) {
        validateAnalyticsRange(from, to);
        return paymentRepository.findRevenueStatsByDateRange(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }

    private TrainerAttendanceMetrics calculateTrainerAttendanceMetrics(String trainerId) {
        long completedSessions = trainingSessionRepository.countCompletedSessionsByTrainer(trainerId);
        long totalClients = attendanceRepository.countAllClientsByTrainer(trainerId);
        long completedBookings = trainingSessionRepository.countCompletedBookingsByTrainer(trainerId);
        long totalAttendance = attendanceRepository.countAllAttendancesByTrainer(trainerId);
        double attendanceRate = completedBookings == 0 ? 0 : (double) totalAttendance / completedBookings * 100.0;

        return TrainerAttendanceMetrics.builder()
                .totalSessions(completedSessions)
                .totalClients(totalClients)
                .attendanceRate(Math.min(100.0, Math.max(0.0, attendanceRate)))
                .build();
    }

    private long calculateMissedSessions(String clientId) {
        long plannedSessions = trainingSessionRepository.countPlannedSessionsByClient(clientId);
        long attendedSessions = attendanceRepository.countAttendedSessionsByClient(clientId);
        return Math.max(plannedSessions - attendedSessions, 0);
    }

    private void validateAnalyticsRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to) || ChronoUnit.DAYS.between(from, to) > MAX_ANALYTICS_RANGE_DAYS) {
            throw new BusinessException(VALIDATION_ERROR);
        }
    }
}
