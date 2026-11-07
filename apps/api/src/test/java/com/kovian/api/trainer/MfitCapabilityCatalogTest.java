package com.kovian.api.trainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MfitCapabilityCatalogTest {
    private final MfitCapabilityCatalog catalog = new MfitCapabilityCatalog();

    @Test
    void exposesOnlyAuditedCapabilitiesAndUniqueKeys() {
        var capabilities = catalog.list();
        Set<String> keys = new HashSet<>();

        assertEquals(17, capabilities.size());
        for (var capability : capabilities) {
            assertTrue(keys.add(capability.key()), "Capability keys must be unique");
            assertEquals("DOCUMENTED_NOT_CONNECTED", capability.availabilityStatus());
            assertEquals("UNVERIFIED", capability.schemaStatus());
        }
    }

    @Test
    void marksEveryExternalWriteAsHumanApprovedAndPreviewedWhenRequired() {
        for (var capability : catalog.list()) {
            if (!capability.readOnly()) {
                assertTrue(capability.requiresPreview(), capability.key());
                assertTrue(capability.requiresHumanApproval(), capability.key());
                assertTrue(capability.requiresIdempotency(), capability.key());
                assertTrue(capability.requiresAudit(), capability.key());
                assertTrue(capability.requiresReconciliation(), capability.key());
                assertEquals("RECONCILE_BEFORE_RETRY", capability.retryPolicy(), capability.key());
            }
        }
    }

    @Test
    void readOnlyOperationsDoNotRequireWriteApproval() {
        for (var capability : catalog.list()) {
            if (capability.readOnly()) {
                assertFalse(capability.requiresPreview(), capability.key());
                assertFalse(capability.requiresHumanApproval(), capability.key());
                assertFalse(capability.requiresIdempotency(), capability.key());
                assertTrue(capability.requiresAudit(), capability.key());
                assertFalse(capability.requiresReconciliation(), capability.key());
                assertEquals("BOUNDED_READ_RETRY", capability.retryPolicy(), capability.key());
            }
        }
    }
}
