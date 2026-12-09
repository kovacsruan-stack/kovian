package com.dev.quikkkk.modules.membership.dto.response;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;

public class RevenueStatsResponse {
    private LocalDate date;
    private BigDecimal revenue;

    public RevenueStatsResponse() {}

    public RevenueStatsResponse(Date date, BigDecimal revenue) {
        this.date = date.toLocalDate();
        this.revenue = revenue;
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public BigDecimal getRevenue() { return revenue; }
    public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }
}
