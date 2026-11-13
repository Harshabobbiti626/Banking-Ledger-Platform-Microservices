package com.banking.ledger.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorDetail {
    private String code;
    private String message;
    private Map<String, String> fieldErrors;
    @Builder.Default
    private Instant timestamp = Instant.now();

    public static ErrorDetail of(String code, String message) {
        return ErrorDetail.builder()
                .code(code)
                .message(message)
                .build();
    }

    public static ErrorDetail of(String code, String message, Map<String, String> fieldErrors) {
        return ErrorDetail.builder()
                .code(code)
                .message(message)
                .fieldErrors(fieldErrors)
                .build();
    }
}
