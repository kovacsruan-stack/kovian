package com.dev.quikkkk.modules.calendar.repository;

import com.dev.quikkkk.modules.calendar.entity.CalendarIntegration;
import com.dev.quikkkk.modules.calendar.enums.CalendarProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ICalendarIntegrationRepository extends JpaRepository<CalendarIntegration, String> {
    Optional<CalendarIntegration> findByUserIdAndProvider(String userId, CalendarProvider provider);
    List<CalendarIntegration> findAllByUserIdAndEnabledTrue(String userId);
}
