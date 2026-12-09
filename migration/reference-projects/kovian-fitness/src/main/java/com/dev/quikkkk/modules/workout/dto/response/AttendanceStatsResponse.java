package com.dev.quikkkk.modules.workout.dto.response;

import java.sql.Date;
import java.time.LocalDate;

public class AttendanceStatsResponse {
    private LocalDate date;
    private Long checkIns;

    public AttendanceStatsResponse() {}

    public AttendanceStatsResponse(Date date, Long checkIns) {
        this.date = date.toLocalDate();
        this.checkIns = checkIns;
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public Long getCheckIns() { return checkIns; }
    public void setCheckIns(Long checkIns) { this.checkIns = checkIns; }
}
