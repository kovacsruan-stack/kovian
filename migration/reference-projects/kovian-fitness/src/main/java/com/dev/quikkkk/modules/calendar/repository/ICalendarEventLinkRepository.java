package com.dev.quikkkk.modules.calendar.repository;

import com.dev.quikkkk.modules.calendar.entity.CalendarEventLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ICalendarEventLinkRepository extends JpaRepository<CalendarEventLink, String> {
    Optional<CalendarEventLink> findByIntegrationIdAndSessionId(String integrationId, String sessionId);
}
