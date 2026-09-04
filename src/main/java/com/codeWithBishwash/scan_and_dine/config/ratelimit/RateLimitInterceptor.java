package com.codeWithBishwash.scan_and_dine.config.ratelimit;

import com.codeWithBishwash.scan_and_dine.enums.RateLimitKeyType;
import com.codeWithBishwash.scan_and_dine.exception.TooManyRequestsException;
import com.codeWithBishwash.scan_and_dine.utils.IpRequestUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RateLimiterService rateLimiterService;
    private final RateLimitProperties rateLimitProperties;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RateLimit rateLimit = handlerMethod.getMethodAnnotation(RateLimit.class);
        if (rateLimit == null || rateLimit.keyType() == RateLimitKeyType.EMAIL) {
            // EMAIL-only limiting is handled inside the service layer, not here
            return true;
        }

        RateLimitProperties.Endpoint config = rateLimitProperties.get(rateLimit.endpoint());
        String clientIp = IpRequestUtil.extractClientIp(request);
        String key = "rl:ip:" + rateLimit.endpoint() + ":" + clientIp;

        boolean allowed = rateLimiterService.isAllowed(
                key, config.getMaxAttemptsPerIp(), Duration.ofMinutes(config.getWindowMinutes()));

        if (!allowed) {
            long retryAfter = rateLimiterService.getRemainingTtl(key);
            throw new TooManyRequestsException(
                    "Too many requests. Try again in " + retryAfter + " seconds.");
        }

        return true;
    }
}