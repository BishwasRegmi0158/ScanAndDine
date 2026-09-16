package com.codeWithBishwash.scan_and_dine.service.document;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
public class ReferenceGeneratorService {


    public Instant[] todayRangeUtc() {
        Instant startOfDay = LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endOfDay = startOfDay.plusSeconds(86400);
        return new Instant[]{startOfDay, endOfDay};
    }

    public String generateDailyRef(String prefix, long countToday) {
        return String.format("%s-%03d", prefix, countToday + 1);
    }
}