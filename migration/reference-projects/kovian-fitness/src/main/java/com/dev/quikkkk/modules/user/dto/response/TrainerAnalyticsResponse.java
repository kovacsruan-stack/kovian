package com.dev.quikkkk.modules.user.dto.response;

public class TrainerAnalyticsResponse {
    private String trainerId;
    private String trainerName;
    private long totalSessions;
    private long totalClients;
    private double attendanceRate;

    public TrainerAnalyticsResponse() {}

    public TrainerAnalyticsResponse(String trainerId, String trainerName, long totalSessions, long totalClients, double attendanceRate) {
        this.trainerId = trainerId;
        this.trainerName = trainerName;
        this.totalSessions = totalSessions;
        this.totalClients = totalClients;
        this.attendanceRate = attendanceRate;
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String trainerId;
        private String trainerName;
        private long totalSessions;
        private long totalClients;
        private double attendanceRate;

        public Builder trainerId(String value) { this.trainerId = value; return this; }
        public Builder trainerName(String value) { this.trainerName = value; return this; }
        public Builder totalSessions(long value) { this.totalSessions = value; return this; }
        public Builder totalClients(long value) { this.totalClients = value; return this; }
        public Builder attendanceRate(double value) { this.attendanceRate = value; return this; }
        public TrainerAnalyticsResponse build() {
            return new TrainerAnalyticsResponse(trainerId, trainerName, totalSessions, totalClients, attendanceRate);
        }
    }

    public String getTrainerId() { return trainerId; }
    public void setTrainerId(String trainerId) { this.trainerId = trainerId; }
    public String getTrainerName() { return trainerName; }
    public void setTrainerName(String trainerName) { this.trainerName = trainerName; }
    public long getTotalSessions() { return totalSessions; }
    public void setTotalSessions(long totalSessions) { this.totalSessions = totalSessions; }
    public long getTotalClients() { return totalClients; }
    public void setTotalClients(long totalClients) { this.totalClients = totalClients; }
    public double getAttendanceRate() { return attendanceRate; }
    public void setAttendanceRate(double attendanceRate) { this.attendanceRate = attendanceRate; }
}
