package com.kovian.api.trainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MfitWorkoutWorkflowStateMachineTest {
    private final MfitWorkoutWorkflowStateMachine machine = new MfitWorkoutWorkflowStateMachine();

    @Test
    void supportsTheHappyPathOnlyAfterPreviewAndExplicitApproval() {
        var state = machine.transition(
            MfitWorkoutWorkflowStateMachine.State.DRAFT,
            MfitWorkoutWorkflowStateMachine.State.VALIDATED
        );
        state = machine.transition(state, MfitWorkoutWorkflowStateMachine.State.PREVIEWED);
        state = machine.transition(state, MfitWorkoutWorkflowStateMachine.State.AWAITING_APPROVAL);
        state = machine.transition(state, MfitWorkoutWorkflowStateMachine.State.CONFIRMING);
        state = machine.transition(state, MfitWorkoutWorkflowStateMachine.State.SUCCEEDED);

        assertEquals(MfitWorkoutWorkflowStateMachine.State.SUCCEEDED, state);
        assertTrue(machine.isTerminal(state));
    }

    @Test
    void rejectsConfirmationBeforePreviewAndApproval() {
        assertThrows(IllegalStateException.class, () ->
            machine.transition(
                MfitWorkoutWorkflowStateMachine.State.DRAFT,
                MfitWorkoutWorkflowStateMachine.State.CONFIRMING
            )
        );
        assertThrows(IllegalStateException.class, () ->
            machine.transition(
                MfitWorkoutWorkflowStateMachine.State.PREVIEWED,
                MfitWorkoutWorkflowStateMachine.State.CONFIRMING
            )
        );
    }

    @Test
    void unknownConfirmationOutcomeMustBeReconciledBeforeCompletion() {
        var state = machine.transition(
            MfitWorkoutWorkflowStateMachine.State.CONFIRMING,
            MfitWorkoutWorkflowStateMachine.State.RECONCILIATION_REQUIRED
        );
        assertFalse(machine.isTerminal(state));
        assertThrows(IllegalStateException.class, () ->
            machine.transition(state, MfitWorkoutWorkflowStateMachine.State.CONFIRMING)
        );
        assertEquals(
            MfitWorkoutWorkflowStateMachine.State.SUCCEEDED,
            machine.transition(state, MfitWorkoutWorkflowStateMachine.State.SUCCEEDED)
        );
    }

    @Test
    void terminalStatesCannotBeReopened() {
        for (var state : new MfitWorkoutWorkflowStateMachine.State[] {
            MfitWorkoutWorkflowStateMachine.State.SUCCEEDED,
            MfitWorkoutWorkflowStateMachine.State.REJECTED,
            MfitWorkoutWorkflowStateMachine.State.FAILED,
            MfitWorkoutWorkflowStateMachine.State.CANCELLED
        }) {
            assertTrue(machine.isTerminal(state));
            assertTrue(machine.allowedTransitions(state).isEmpty());
            assertThrows(IllegalStateException.class, () ->
                machine.transition(state, MfitWorkoutWorkflowStateMachine.State.DRAFT)
            );
        }
    }
}
