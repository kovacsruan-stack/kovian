package com.kovian.api.trainer.domain;

import static com.kovian.api.trainer.domain.DataFact.requireText;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Session-RPE aggregation. All outputs are descriptive and never diagnostic. */
public final class TrainingLoadAnalyzer {
    private TrainingLoadAnalyzer() {}

    public static Analysis analyze(List<SessionLoadRecord> records) {
        if (records == null) throw new IllegalArgumentException("records are required.");
        Set<String> ids = new HashSet<>();
        Map<LocalDate, WeekAccumulator> weeks = new HashMap<>();
        List<ExcludedRecord> excluded = new ArrayList<>();
        String studentKey = null;

        for (SessionLoadRecord record : records) {
            if (record == null) throw new IllegalArgumentException("session record must not be null.");
            String sessionId = requireText(record.sessionId(), "sessionId");
            String recordStudent = requireText(record.studentKey(), "studentKey");
            if (!ids.add(sessionId)) throw new IllegalArgumentException("Duplicate sessionId: " + sessionId + ".");
            if (studentKey != null && !studentKey.equals(recordStudent)) {
                throw new IllegalArgumentException("Training load analysis accepts one student at a time.");
            }
            studentKey = recordStudent;

            Instant completedAt;
            try {
                completedAt = Instant.parse(record.completedAt());
            } catch (RuntimeException exception) {
                excluded.add(new ExcludedRecord(sessionId, "invalid_completed_at"));
                continue;
            }
            if (!Double.isFinite(record.durationMinutes()) || record.durationMinutes() <= 0
                || record.durationMinutes() > 1440 || !Double.isFinite(record.sessionRpe())
                || record.sessionRpe() < 0 || record.sessionRpe() > 10) {
                excluded.add(new ExcludedRecord(sessionId, "invalid_duration_or_session_rpe"));
                continue;
            }

            LocalDate date = completedAt.atZone(ZoneOffset.UTC).toLocalDate();
            LocalDate weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            WeekAccumulator accumulator = weeks.computeIfAbsent(weekStart, ignored -> new WeekAccumulator());
            accumulator.dailyLoads.merge(date, record.durationMinutes() * record.sessionRpe(), Double::sum);
            accumulator.completedSessions++;
        }

        List<WeeklyLoad> weeklyLoads = weeks.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> summarizeWeek(entry.getKey(), entry.getValue()))
            .toList();

        return new Analysis(studentKey == null ? "" : studentKey, weeklyLoads, excluded, List.of(
            "Carga sessão-RPE = duração em minutos × PSE da sessão; depende de autorrelato consistente.",
            "Semanas são agrupadas em UTC e dias sem sessão são zero apenas dentro de semanas com dados.",
            "Monotonia e strain são descritores históricos; não diagnosticam fadiga, risco de lesão ou prontidão.",
            "Não comparar diretamente alunos, modalidades ou escalas de PSE diferentes sem padronização."
        ));
    }

    private static WeeklyLoad summarizeWeek(LocalDate weekStart, WeekAccumulator accumulator) {
        double[] days = new double[7];
        for (int index = 0; index < days.length; index++) {
            days[index] = accumulator.dailyLoads.getOrDefault(weekStart.plusDays(index), 0.0);
        }
        double total = 0;
        for (double day : days) total += day;
        double mean = total / 7.0;
        double variance = 0;
        for (double day : days) variance += Math.pow(day - mean, 2);
        variance /= 7.0;
        double standardDeviation = Math.sqrt(variance);
        Double monotony = standardDeviation == 0 ? null : mean / standardDeviation;
        Double strain = monotony == null ? null : total * monotony;
        return new WeeklyLoad(
            weekStart,
            accumulator.completedSessions,
            round2(total),
            round2(mean),
            round2(standardDeviation),
            monotony == null ? null : round2(monotony),
            strain == null ? null : round2(strain),
            "DESCRIPTIVE_ONLY"
        );
    }

    private static double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static final class WeekAccumulator {
        private final Map<LocalDate, Double> dailyLoads = new HashMap<>();
        private int completedSessions;
    }

    public record SessionLoadRecord(String sessionId, String studentKey, String completedAt,
                                    double durationMinutes, double sessionRpe) {}
    public record ExcludedRecord(String sessionId, String reason) {}
    public record WeeklyLoad(LocalDate weekStart, int completedSessions, double totalLoad,
                             double meanDailyLoad, double standardDeviation, Double monotony,
                             Double strain, String interpretation) {}
    public record Analysis(String studentKey, List<WeeklyLoad> weeks,
                           List<ExcludedRecord> excludedRecords, List<String> limitations) {
        public Analysis {
            weeks = List.copyOf(weeks);
            excludedRecords = List.copyOf(excludedRecords);
            limitations = List.copyOf(limitations);
        }
    }
}
