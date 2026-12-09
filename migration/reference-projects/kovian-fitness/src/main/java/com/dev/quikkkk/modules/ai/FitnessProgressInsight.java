package com.dev.quikkkk.modules.ai;

import java.math.BigDecimal;

/** Produces descriptive progress signals, not medical diagnoses or autonomous plan changes. */
public final class FitnessProgressInsight {
    public record Result(BigDecimal delta, String direction, boolean reviewRecommended) {}
    public Result compare(BigDecimal previous, BigDecimal current) {
        if (previous == null || current == null) throw new IllegalArgumentException("Progress values are required");
        var delta = current.subtract(previous);
        return new Result(delta, delta.signum() > 0 ? "UP" : delta.signum() < 0 ? "DOWN" : "STABLE", false);
    }
}
