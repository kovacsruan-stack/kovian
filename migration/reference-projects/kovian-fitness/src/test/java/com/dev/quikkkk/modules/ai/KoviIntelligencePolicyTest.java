package com.dev.quikkkk.modules.ai;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class KoviIntelligencePolicyTest {
 @Test void tenantAndPermissionAreRequired(){assertTrue(KoviIntelligencePolicy.allowsRead("fitness.read","t1","t1"));assertFalse(KoviIntelligencePolicy.allowsRead("fitness.read","t1","t2"));}
 @Test void mutationsRemainDisabled(){assertFalse(KoviIntelligencePolicy.allowsMutation("fitness.mutation"));}
}
