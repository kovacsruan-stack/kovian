package com.dev.quikkkk.modules.ai;

/** Deterministic adherence metrics; read-only and bounded. */
public final class FitnessAdherenceEngine {
    public record Result(int planned, int completed, double rate, String status) {}
    public Result calculate(int planned, int completed) {
        if (planned < 0 || planned > 1000 || completed < 0 || completed > planned) throw new IllegalArgumentException("Invalid adherence values");
        double rate = planned == 0 ? 0.0 : (double) completed / planned;
        String status = rate >= .8 ? "GOOD" : rate >= .5 ? "REVIEW" : "LOW";
        return new Result(planned, completed, rate, status);
    }
}
