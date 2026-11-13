package com.banking.ledger.service;

import com.banking.ledger.common.enums.EntryDirection;
import com.banking.ledger.common.util.MoneyUtils;
import com.banking.ledger.common.util.MoneyUtils.PostingLeg;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Zero-Sum Invariant Mathematical Stress Suite")
class ZeroSumInvariantStressTest {

    @Test
    @DisplayName("Should preserve mathematical zero-sum invariant across 10,000 paired transactions")
    void shouldPreserveZeroSumInvariantAcrossBatches() {
        for (int batch = 0; batch < 100; batch++) {
            List<PostingLeg> legs = new ArrayList<>();
            BigDecimal batchTotal = BigDecimal.ZERO;

            for (int i = 0; i < 100; i++) {
                double rawAmount = ThreadLocalRandom.current().nextDouble(1.0, 5000.0);
                BigDecimal amount = MoneyUtils.scale(BigDecimal.valueOf(rawAmount));
                batchTotal = batchTotal.add(amount);

                // Debit Leg
                legs.add(new PostingLeg(EntryDirection.DEBIT, amount));

                // Credit Leg
                legs.add(new PostingLeg(EntryDirection.CREDIT, amount));
            }

            assertTrue(MoneyUtils.verifyZeroSum(legs),
                    "Batch " + batch + " violated zero-sum invariant for total volume " + batchTotal);
        }
    }
}
