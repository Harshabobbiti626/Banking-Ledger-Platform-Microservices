package com.banking.ledger.service.controller;

import com.banking.ledger.common.dto.ApiResponse;
import com.banking.ledger.common.dto.LedgerEntryDto;
import com.banking.ledger.service.service.LedgerIntegrityService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ledger")
@RequiredArgsConstructor
public class LedgerAuditController {

    private final LedgerIntegrityService ledgerIntegrityService;

    @GetMapping("/entries")
    public ResponseEntity<ApiResponse<List<LedgerEntryDto>>> getRecentEntries(
            @RequestParam(value = "limit", defaultValue = "50") int limit
    ) {
        List<LedgerEntryDto> entries = ledgerIntegrityService.getRecentLedgerEntries(limit);
        return ResponseEntity.ok(ApiResponse.ok(entries));
    }

    @GetMapping("/verify-integrity")
    public ResponseEntity<ApiResponse<LedgerIntegrityService.IntegrityVerificationReport>> verifyIntegrity() {
        LedgerIntegrityService.IntegrityVerificationReport report = ledgerIntegrityService.verifyLedgerIntegrity();
        return ResponseEntity.ok(ApiResponse.ok(report));
    }
}
