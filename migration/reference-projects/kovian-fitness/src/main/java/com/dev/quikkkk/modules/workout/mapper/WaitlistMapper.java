package com.dev.quikkkk.modules.workout.mapper;

import com.dev.quikkkk.modules.user.dto.response.ClientShortResponse;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.workout.dto.response.WaitlistResponse;
import com.dev.quikkkk.modules.workout.entity.SessionWaitlist;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.modules.workout.enums.WaitlistStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class WaitlistMapper {
    public SessionWaitlist toEntity(TrainingSession session, ClientProfile client, int newPosition) {
        return SessionWaitlist.builder()
                .session(session)
                .client(client)
                .position(newPosition)
                .status(WaitlistStatus.WAITING)
                .joinedAt(LocalDateTime.now())
                .build();
    }

    public WaitlistResponse toResponse(SessionWaitlist waitlist) {
        return WaitlistResponse.builder()
                .id(waitlist.getId())
                .sessionId(waitlist.getSession().getId())
                .position(waitlist.getPosition())
                .status(waitlist.getStatus())
                .joinedAt(waitlist.getJoinedAt())
                .message("You are successfully joined at session. Your position: " + waitlist.getPosition())
                .estimatedWait(estimatedWait(waitlist))
                .client(ClientShortResponse.builder()
                        .clientId(waitlist.getClient().getId())
                        .clientFirstname(waitlist.getClient().getFirstname())
                        .clientLastname(waitlist.getClient().getLastname())
                        .build())
                .build();
    }

    private String estimatedWait(SessionWaitlist waitlist) {
        int position = Math.max(1, waitlist.getPosition() == null ? 1 : waitlist.getPosition());
        TrainingSession session = waitlist.getSession();
        if (session == null || session.getStartTime() == null || session.getEndTime() == null) return "A definir";
        long minutes = Math.max(1, java.time.Duration.between(session.getStartTime(), session.getEndTime()).toMinutes());
        long total = minutes * position;
        if (total < 60) return "Aproximadamente " + total + " min, dependendo de liberações.";
        long hours = total / 60;
        long remainder = total % 60;
        return remainder == 0 ? "Aproximadamente " + hours + " h, dependendo de liberações." : "Aproximadamente " + hours + " h e " + remainder + " min, dependendo de liberações.";
    }
}
