package com.kovian.api.trainer;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Server-side lifecycle policy for one MFIT workout mutation.
 *
 * This class deliberately contains no provider transport or persistence. Those
 * concerns belong to the Integration Hub adapter and tenant-scoped repository.
 * Every transition must be checked here before a state change is persisted.
 */
public final class MfitWorkoutWorkflowStateMachine {
    private static final Map<State, Set<State>> TRANSITIONS = transitions();

    public State transition(State current, State requested) {
        if (current == null || requested == null) {
            throw new IllegalArgumentException("Current and requested workflow states are required.");
        }
        if (!TRANSITIONS.getOrDefault(current, Set.of()).contains(requested)) {
            throw new IllegalStateException(
                "Invalid MFIT workout workflow transition: " + current + " -> " + requested
            );
        }
        return requested;
    }

    public Set<State> allowedTransitions(State current) {
        if (current == null) {
            throw new IllegalArgumentException("Current workflow state is required.");
        }
        return TRANSITIONS.getOrDefault(current, Set.of());
    }

    public boolean isTerminal(State state) {
        if (state == null) {
            throw new IllegalArgumentException("Workflow state is required.");
        }
        return TRANSITIONS.getOrDefault(state, Set.of()).isEmpty();
    }

    private static Map<State, Set<State>> transitions() {
        Map<State, Set<State>> result = new EnumMap<>(State.class);
        result.put(State.DRAFT, Set.of(State.VALIDATED, State.CANCELLED));
        result.put(State.VALIDATED, Set.of(State.PREVIEWED, State.NEEDS_CLARIFICATION, State.FAILED, State.CANCELLED));
        result.put(State.PREVIEWED, Set.of(State.AWAITING_APPROVAL, State.PREVIEW_EXPIRED, State.REJECTED));
        result.put(State.AWAITING_APPROVAL, Set.of(State.CONFIRMING, State.PREVIEW_EXPIRED, State.REJECTED));
        result.put(State.CONFIRMING, Set.of(State.SUCCEEDED, State.FAILED, State.RECONCILIATION_REQUIRED));
        result.put(State.RECONCILIATION_REQUIRED, Set.of(State.SUCCEEDED, State.FAILED, State.PREVIEW_EXPIRED));
        result.put(State.NEEDS_CLARIFICATION, Set.of(State.DRAFT, State.CANCELLED));
        result.put(State.PREVIEW_EXPIRED, Set.of(State.VALIDATED, State.CANCELLED));
        result.put(State.SUCCEEDED, Set.of());
        result.put(State.REJECTED, Set.of());
        result.put(State.FAILED, Set.of());
        result.put(State.CANCELLED, Set.of());
        return Map.copyOf(result);
    }

    public enum State {
        DRAFT,
        VALIDATED,
        PREVIEWED,
        AWAITING_APPROVAL,
        CONFIRMING,
        SUCCEEDED,
        NEEDS_CLARIFICATION,
        PREVIEW_EXPIRED,
        REJECTED,
        FAILED,
        RECONCILIATION_REQUIRED,
        CANCELLED
    }
}
