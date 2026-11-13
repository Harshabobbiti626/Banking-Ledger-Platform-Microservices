package com.banking.ledger.service.controller;

import com.banking.ledger.common.dto.ApiResponse;
import com.banking.ledger.common.dto.TransferRequest;
import com.banking.ledger.common.dto.TransferResponse;
import com.banking.ledger.service.service.LedgerEngine;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final LedgerEngine ledgerEngine;

    @PostMapping
    public ResponseEntity<ApiResponse<TransferResponse>> initiateTransfer(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody TransferRequest request
    ) {
        String effectiveKey = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey
                : UUID.randomUUID().toString();

        log.info("Received transfer request with idempotencyKey: {}, from {} to {}, amount: {} {}",
                effectiveKey, request.getSourceAccountId(), request.getDestinationAccountId(),
                request.getAmount(), request.getCurrency());

        TransferResponse response = ledgerEngine.executeTransfer(effectiveKey, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }
}
