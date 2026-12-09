package com.dev.quikkkk.modules.ai;

/** Side-effect-free training scenario primitive. Suggestions must remain trainer-controlled. */
public final class FitnessScenarioService {
    public record Scenario(int sessionsPerWeek, int weeks, double adherence) {}
    public record Result(int plannedSessions, int expectedSessions, double adherence) {}
    public Result simulate(Scenario s) {
        if (s == null || s.sessionsPerWeek() < 1 || s.sessionsPerWeek() > 14 || s.weeks() < 1 || s.weeks() > 52 || s.adherence() < 0 || s.adherence() > 1) throw new IllegalArgumentException("Scenario is out of bounds");
        int planned = s.sessionsPerWeek() * s.weeks();
        return new Result(planned, (int) Math.round(planned * s.adherence()), s.adherence());
    }
}
