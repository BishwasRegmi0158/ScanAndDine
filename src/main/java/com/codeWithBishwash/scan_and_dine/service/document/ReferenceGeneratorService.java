package com.codeWithBishwash.scan_and_dine.service.document;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class ReferenceGeneratorService {

    private static final ZoneId RESTAURANT_ZONE = ZoneId.of("Asia/Kathmandu");

    public LocalDate today() {
        return LocalDate.now(RESTAURANT_ZONE);
    }

    // count is already the post-increment value — no +1 here.
    public String generateDailyRef(String prefix, long count) {
        return String.format("%s-%03d", prefix, count);
    }
}