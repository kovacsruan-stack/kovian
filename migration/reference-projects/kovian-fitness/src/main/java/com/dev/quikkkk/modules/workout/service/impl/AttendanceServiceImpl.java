package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.dto.response.AttendanceResponse;
import com.dev.quikkkk.modules.workout.dto.response.AttendanceSessionResponse;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.workout.mapper.AttendanceMapper;
import com.dev.quikkkk.modules.workout.repository.IAttendanceRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.modules.workout.service.IAttendanceService;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.SESSION_NOT_FOUND;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceServiceImpl implements IAttendanceService {
    private final IAttendanceRepository attendanceRepository;
    private final ITrainingSessionRepository trainingSessionRepository;
    private final AttendanceMapper attendanceMapper;
    private final ClientProfileUtils clientProfileUtils;
    private final ITrainerProfileRepository trainerProfileRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getMyAttendance() {
        ClientProfile client = clientProfileUtils.getCurrentClientProfile();
        return attendanceRepository.findAllByClientId(client.getId()).stream()
                .map(attendanceMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceSessionResponse> getAttendanceBySession(String sessionId) {
        TrainingSession session = trainingSessionRepository.findById(sessionId)
                .orElseThrow(() -> new BusinessException(SESSION_NOT_FOUND));
        TrainerProfile trainer = trainerProfileRepository.findTrainerProfileByUserId(SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_NOT_FOUND));
        if (session.getTrainer() == null || !session.getTrainer().getId().equals(trainer.getId())) {
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.UNAUTHORIZED_USER);
        }

        return attendanceRepository.findAllBySessionId(session.getId()).stream()
                .map(attendanceMapper::toResponseForTrainer)
                .toList();
    }
}
