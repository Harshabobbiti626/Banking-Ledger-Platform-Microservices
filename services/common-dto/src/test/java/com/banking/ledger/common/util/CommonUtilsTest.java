package com.banking.ledger.common.util;

import com.banking.ledger.common.enums.EntryDirection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CommonUtilsTest {

    @Test
    @DisplayName("HashUtils should deterministically compute running SHA-256 hash")
    void testRunningHashCalculation() {
        UUID entryId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("150.00");
        Instant now = Instant.now();

        String hash1 = HashUtils.computeRunningHash(
                HashUtils.GENESIS_HASH, entryId, accountId, amount, EntryDirection.DEBIT, now
        );
        String hash2 = HashUtils.computeRunningHash(
                HashUtils.GENESIS_HASH, entryId, accountId, amount, EntryDirection.DEBIT, now
        );

        assertThat(hash1).isNotEmpty();
        assertThat(hash1).hasSize(64);
        assertThat(hash1).isEqualTo(hash2);

        // Chain verification
        UUID nextEntryId = UUID.randomUUID();
        String nextHash = HashUtils.computeRunningHash(
                hash1, nextEntryId, accountId, new BigDecimal("50.00"), EntryDirection.CREDIT, now.plusSeconds(5)
        );
        assertThat(nextHash).isNotEqualTo(hash1);
    }

    @Test
    @DisplayName("MoneyUtils should enforce zero-sum invariant for double-entry bookkeeping")
    void testZeroSumInvariant() {
        var legs = List.of(
                new MoneyUtils.PostingLeg(EntryDirection.DEBIT, new BigDecimal("250.0000")),
                new MoneyUtils.PostingLeg(EntryDirection.CREDIT, new BigDecimal("250.0000"))
        );
        assertThat(MoneyUtils.verifyZeroSum(legs)).isTrue();

        var unbalanced = List.of(
                new MoneyUtils.PostingLeg(EntryDirection.DEBIT, new BigDecimal("250.0000")),
                new MoneyUtils.PostingLeg(EntryDirection.CREDIT, new BigDecimal("249.9999"))
        );
        assertThat(MoneyUtils.verifyZeroSum(unbalanced)).isFalse();
    }
}
