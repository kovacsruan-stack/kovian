package com.kovian.api.trainer.mcp;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Registry containing the exact contract specifications, constraints, and limitations
 * of the 8 tools and 31 operations discovered during the MFIT Personal MCP audit.
 */
@Component
public class MfitMcpContractRegistry {

    public static final String SERVER_ENDPOINT = "https://mcp.mfitpersonal.com.br/mcp";
    public static final String CONNECTOR_NAME = "MFIT Personal";
    public static final String SERVER_AVAILABILITY = "UNAVAILABLE_PENDING_AUTHORIZATION";

    // Known limitations discovered in audit
    public static final Set<String> UNSUPPORTED_FEATURES = Set.of(
        "clients.bulk_roster_export",
        "clients.create",
        "clients.delete",
        "groups.delete",
        "exercises.delete",
        "exercises.videos_and_images",
        "exercises.equipment_details",
        "evaluations.direct_physical_write",
        "notifications.whatsapp_sms_email",
        "notifications.recurring_schedule",
        "financial.invoicing_and_payments",
        "agenda.appointment_booking"
    );

    public List<MfitMcpTool> getAllTools() {
        return Arrays.asList(MfitMcpTool.values());
    }

    public List<MfitMcpOperation> getAllOperations() {
        return Arrays.asList(MfitMcpOperation.values());
    }

    public int totalToolCount() {
        return MfitMcpTool.values().length;
    }

    public int totalOperationCount() {
        return MfitMcpOperation.values().length;
    }

    public int executedOperationsCount() {
        return (int) Arrays.stream(MfitMcpOperation.values())
            .filter(MfitMcpOperation::wasExecutedInClaudeAudit)
            .count();
    }

    public int confirmedWritesCount() {
        return 0; // Exactly 0 confirmed writes during audit
    }

    public boolean isFeatureUnsupported(String featureKey) {
        if (featureKey == null || featureKey.isBlank()) {
            return false;
        }
        return UNSUPPORTED_FEATURES.contains(featureKey.trim().toLowerCase());
    }

    public Map<String, Object> getWorkoutEditingRules() {
        return Map.of(
            "requireCompletePlanOnEdit", true,
            "omittedItemsAreDeleted", true,
            "preserveExistingEditTokens", true,
            "reservedNewItemIdentifier", "new",
            "requireCompletePaginationBeforeEdit", true,
            "useExerciseReplacementForSingleItem", true,
            "presetAppendModeRequiresExplicitRequest", true,
            "presetApplyCanResetProgress", true
        );
    }
}
