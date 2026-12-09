package com.dev.quikkkk.core.utils;

import jakarta.servlet.http.HttpServletRequest;

public final class ClientIpUtils {
    private ClientIpUtils() {
    }

    /**
     * The application delegates trusted proxy header processing to Spring's
     * ForwardedHeaderFilter/server.forward-headers-strategy configuration.
     * Reading arbitrary client-supplied proxy headers here would allow IP spoofing.
     */
    public static String getClientIpAddress(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        return remoteAddr == null || remoteAddr.isBlank() ? "unknown" : remoteAddr;
    }
}
