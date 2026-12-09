package com.dev.quikkkk.modules.ai;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class FitnessIntelligencePrimitivesTest {
 @Test void adherenceIsBounded(){var r=new FitnessAdherenceEngine().calculate(10,8);assertEquals("GOOD",r.status());assertEquals(.8,r.rate());}
 @Test void progressIsDescriptive(){var r=new FitnessProgressInsight().compare(BigDecimal.TEN,BigDecimal.valueOf(12));assertEquals("UP",r.direction());}
 @Test void scenarioDoesNotMutate(){var r=new FitnessScenarioService().simulate(new FitnessScenarioService.Scenario(3,4,.75));assertEquals(12,r.plannedSessions());assertEquals(9,r.expectedSessions());}
}
