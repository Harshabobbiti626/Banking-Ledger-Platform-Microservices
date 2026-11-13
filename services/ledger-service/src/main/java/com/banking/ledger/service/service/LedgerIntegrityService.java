package com.banking.ledger.service.service;

import com.banking.ledger.common.dto.LedgerEntryDto;
import com.banking.ledger.common.enums.EntryDirection;
import com.banking.ledger.common.util.HashUtils;
import com.banking.ledger.common.util.MoneyUtils;
import com.banking.ledger.service.entity.LedgerEntryEntity;
import com.banking.ledger.service.repository.LedgerEntryRepository;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class LedgerIntegrityService {

    private final LedgerEntryRepository ledgerEntryRepository;

    @Data
    @Builder
    public static class IntegrityVerificationReport {
        private boolean valid;
        private int totalEntriesEvaluated;
        private BigDecimal totalDebits;
        private BigDecimal totalCredits;
        private BigDecimal netTrialBalanceDifference;
        private boolean trialBalanceBalanced;
        private String failedEntryId;
        private String details;
    }

    @Transactional(readOnly = true)
    public IntegrityVerificationReport verifyLedgerIntegrity() {
        List<LedgerEntryEntity> entries = ledgerEntryRepository.findAllInChronologicalOrder();

        String expectedPreviousHash = HashUtils.GENESIS_HASH;
        BigDecimal totalDebits = MoneyUtils.ZERO;
        BigDecimal totalCredits = MoneyUtils.ZERO;

        for (int i = 0; i < entries.size(); i++) {
            LedgerEntryEntity entry = entries.get(i);

            Instant entryTime = entry.getCreatedAt() != null
                    ? entry.getCreatedAt().truncatedTo(java.time.temporal.ChronoUnit.MILLIS)
                    : null;

            // Recompute running hash using verified previous hash
            String calculatedHash = HashUtils.computeRunningHash(
                    expectedPreviousHash,
                    entry.getId(),
                    entry.getAccount().getId(),
                    entry.getAmount(),
                    entry.getDirection(),
                    entryTime
            );

            if (!calculatedHash.equalsIgnoreCase(entry.getRunningHash())) {
                log.error("Cryptographic chain broken at entry index {}: stored={}, calculated={}",
                        i, entry.getRunningHash(), calculatedHash);
                return IntegrityVerificationReport.builder()
                        .valid(false)
                        .totalEntriesEvaluated(i + 1)
                        .totalDebits(totalDebits)
                        .totalCredits(totalCredits)
                        .netTrialBalanceDifference(totalDebits.subtract(totalCredits))
                        .trialBalanceBalanced(false)
                        .failedEntryId(entry.getId().toString())
                        .details(String.format("Hash mismatch at entry index %d. Cryptographic tamper detected!", i))
                        .build();
            }

            // Accumulate debits and credits for Trial Balance verification
            if (entry.getDirection() == EntryDirection.DEBIT) {
                totalDebits = totalDebits.add(entry.getAmount());
            } else if (entry.getDirection() == EntryDirection.CREDIT) {
                totalCredits = totalCredits.add(entry.getAmount());
            }

            expectedPreviousHash = calculatedHash;
        }

        BigDecimal netDiff = MoneyUtils.scale(totalDebits.subtract(totalCredits));
        boolean isBalanced = MoneyUtils.isZero(netDiff);

        return IntegrityVerificationReport.builder()
                .valid(true)
                .totalEntriesEvaluated(entries.size())
                .totalDebits(MoneyUtils.scale(totalDebits))
                .totalCredits(MoneyUtils.scale(totalCredits))
                .netTrialBalanceDifference(netDiff)
                .trialBalanceBalanced(isBalanced)
                .details(isBalanced
                        ? "Prism Cryptographic Hash Chain verified. Zero-Sum Trial Balance strictly conserved."
                        : "Hash chain intact but non-zero Trial Balance detected across ledger accounts!")
                .build();
    }

    @Transactional(readOnly = true)
    public List<LedgerEntryDto> getRecentLedgerEntries(int limit) {
        List<LedgerEntryEntity> entities = ledgerEntryRepository.findAllByOrderByCreatedAtDesc(
                org.springframework.data.domain.PageRequest.of(0, limit)
        ).getContent();

        List<LedgerEntryDto> dtos = new ArrayList<>();
        for (LedgerEntryEntity e : entities) {
            dtos.add(LedgerEntryDto.builder()
                    .id(e.getId())
                    .journalEntryId(e.getJournalEntry().getId())
                    .transferId(e.getJournalEntry().getTransferId())
                    .accountId(e.getAccount().getId())
                    .accountNumber(e.getAccount().getAccountNumber())
                    .direction(e.getDirection())
                    .amount(e.getAmount())
                    .runningHash(e.getRunningHash())
                    .createdAt(e.getCreatedAt())
                    .build());
        }
        return dtos;
    }
}
