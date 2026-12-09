package com.dev.quikkkk.modules.calendar.service;

import com.dev.quikkkk.modules.calendar.dto.CalendarIntegrationResponse;
import com.dev.quikkkk.modules.calendar.enums.CalendarProvider;

import java.util.List;

public interface ICalendarIntegrationService {
    String authorizationUrl(CalendarProvider provider);
    void handleCallback(CalendarProvider provider, String code, String state);
    List<CalendarIntegrationResponse> getMyIntegrations();
    void disconnect(CalendarProvider provider);
    int sync(CalendarProvider provider);
}
