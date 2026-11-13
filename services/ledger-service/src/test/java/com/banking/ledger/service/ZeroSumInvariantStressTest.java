package com.banking.ledger.service;

import com.banking.ledger.common.dto.LedgerEntryDto;
import com.banking.ledger.common.enums.EntryDirection;
import com.banking.ledger.common.util.MoneyUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Zero-Sum Invariant Mathematical Stress Suite")
class ZeroSumInvariantStressTest {

    @Test
    @DisplayName("Should preserve mathematical zero-sum invariant across 10,000 paired transactions")
    void shouldPreserveZeroSumInvariantAcrossBatches() {
        for (int batch = 0; batch < 100; batch++) {
            List<LedgerEntryDto> entries = new ArrayList<>();
            BigDecimal batchTotal = BigDecimal.ZERO;

            for (int i = 0; i < 100; i++) {
                double rawAmount = ThreadLocalRandom.current().nextDouble(1.0, 5000.0);
                BigDecimal amount = MoneyUtils.format(BigDecimal.valueOf(rawAmount));
                batchTotal = batchTotal.add(amount);

                // Debit Leg
                entries.add(LedgerEntryDto.builder()
                        .id(UUID.randomUUID())
                        .accountId(UUID.randomUUID())
                        .direction(EntryDirection.DEBIT)
                        .amount(amount)
                        .runningBalance(BigDecimal.valueOf(100000).subtract(amount))
                        .runningHash("test-hash-dr-" + i)
                        .timestamp(Instant.now())
                        .build());

                // Credit Leg
                entries.add(LedgerEntryDto.builder()
                        .id(UUID.randomUUID())
                        .accountId(UUID.randomUUID())
                        .direction(EntryDirection.CREDIT)
                        .amount(amount)
                        .runningBalance(BigDecimal.valueOf(50000).add(amount))
                        .runningHash("test-hash-cr-" + i)
                        .timestamp(Instant.now().plusMillis(1))
                        .build());
            }

            assertTrue(MoneyUtils.isZeroSum(entries),
                    "Batch " + batch + " violated zero-sum invariant for total volume " + batchTotal);
        }
    }
}
