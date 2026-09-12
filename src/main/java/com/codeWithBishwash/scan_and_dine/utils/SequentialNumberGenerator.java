package com.codeWithBishwash.scan_and_dine.utils;

import org.springframework.stereotype.Component;

@Component
public class SequentialNumberGenerator {

    public String generate(String prefix, int currentYear, long countSoFarThisYear) {
        return prefix + "-" + currentYear + "-" + String.format("%04d", countSoFarThisYear + 1);
    }
}