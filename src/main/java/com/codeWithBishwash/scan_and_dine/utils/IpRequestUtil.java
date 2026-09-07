package com.codeWithBishwash.scan_and_dine.utils;

import jakarta.servlet.http.HttpServletRequest;

public final class IpRequestUtil {

    private IpRequestUtil() {}

    public static String extractClientIp(HttpServletRequest request) {

        return request.getRemoteAddr(); // Build in method
    }
}