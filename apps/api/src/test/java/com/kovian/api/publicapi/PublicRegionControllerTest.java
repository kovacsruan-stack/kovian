package com.kovian.api.publicapi;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PublicRegionControllerTest {

    @Test
    void ignoresClientSuppliedCountryHeadersUnlessTrustedEdgeIsEnabled() {
        PublicRegionController controller = new PublicRegionController(false);

        assertEquals(Map.of("countryCode", ""), controller.region("BR", "US"));
        assertEquals(Map.of("countryCode", ""), controller.region(null, "CA"));
    }

    @Test
    void prefersValidCloudflareCountryAndNormalizesCase() {
        PublicRegionController controller = new PublicRegionController(true);

        assertEquals(Map.of("countryCode", "BR"), controller.region(" br ", "CA"));
    }

    @Test
    void fallsBackToValidVercelCountryWhenCloudflareHeaderIsInvalid() {
        PublicRegionController controller = new PublicRegionController(true);

        assertEquals(Map.of("countryCode", "CA"), controller.region("XX", " ca "));
        assertEquals(Map.of("countryCode", ""), controller.region("not-a-country", "ZZZ"));
    }
}
