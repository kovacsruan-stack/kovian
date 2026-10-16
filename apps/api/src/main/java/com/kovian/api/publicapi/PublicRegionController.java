package com.kovian.api.publicapi;

import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public country-only localization hint. No IP address is read or persisted.
 * Enable proxy headers only when the ingress overwrites client-supplied geo headers.
 */
@RestController
public class PublicRegionController {
    private final boolean trustProxyHeaders;

    public PublicRegionController(
        @Value("${kovian.public-region.trust-proxy-headers:false}") boolean trustProxyHeaders
    ) {
        this.trustProxyHeaders = trustProxyHeaders;
    }

    @GetMapping("/api/public/region")
    public Map<String, String> region(
        @RequestHeader(name = "CF-IPCountry", required = false) String cloudflareCountry,
        @RequestHeader(name = "x-vercel-ip-country", required = false) String vercelCountry
    ) {
        if (!trustProxyHeaders) return Map.of("countryCode", "");
        String candidate = validCountry(cloudflareCountry);
        if (candidate == null) candidate = validCountry(vercelCountry);
        return Map.of("countryCode", candidate == null ? "" : candidate);
    }

    private static String validCountry(String value) {
        if (value == null) return null;
        String country = value.trim().toUpperCase(Locale.ROOT);
        return country.matches("[A-Z]{2}") && !country.equals("XX") ? country : null;
    }
}
