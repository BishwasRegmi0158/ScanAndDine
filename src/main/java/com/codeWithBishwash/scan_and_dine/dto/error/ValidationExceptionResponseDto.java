package com.codeWithBishwash.scan_and_dine.dto.error;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;


@Data
@AllArgsConstructor
public class ValidationExceptionResponseDto {
    private LocalDateTime timestamp;
    private int status;
    private String message;
    private String path;
    private String errorMessage;

    private Map<String, String> fieldErrors;
}
