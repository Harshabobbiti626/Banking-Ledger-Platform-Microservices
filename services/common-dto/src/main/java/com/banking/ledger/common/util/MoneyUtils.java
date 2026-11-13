package com.banking.ledger.common.util;

import com.banking.ledger.common.enums.EntryDirection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public final class MoneyUtils {

    public static final int STANDARD_SCALE = 4;
    public static final RoundingMode STANDARD_ROUNDING = RoundingMode.HALF_EVEN;
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(STANDARD_SCALE, STANDARD_ROUNDING);

    private MoneyUtils() {
        // Utility class
    }

    public static BigDecimal scale(BigDecimal amount) {
        if (amount == null) {
            return ZERO;
        }
        return amount.setScale(STANDARD_SCALE, STANDARD_ROUNDING);
    }

    public static String format(BigDecimal amount) {
        return scale(amount).toPlainString();
    }

    public static boolean isZero(BigDecimal amount) {
        if (amount == null) {
            return true;
        }
        return scale(amount).compareTo(ZERO) == 0;
    }

    public static boolean isPositive(BigDecimal amount) {
        if (amount == null) {
            return false;
        }
        return scale(amount).compareTo(ZERO) > 0;
    }

    /**
     * Mathematical Zero-Sum Verification for Double-Entry Ledger Bookkeeping.
     * sum(Debits) - sum(Credits) == 0
     */
    public record PostingLeg(EntryDirection direction, BigDecimal amount) {}

    public static boolean verifyZeroSum(List<PostingLeg> legs) {
        if (legs == null || legs.isEmpty()) {
            return false;
        }

        BigDecimal netSum = ZERO;
        for (PostingLeg leg : legs) {
            if (leg == null || leg.amount() == null || !isPositive(leg.amount())) {
                return false;
            }
            BigDecimal scaledAmount = scale(leg.amount());
            if (leg.direction() == EntryDirection.DEBIT) {
                netSum = netSum.add(scaledAmount);
            } else if (leg.direction() == EntryDirection.CREDIT) {
                netSum = netSum.subtract(scaledAmount);
            }
        }
        return isZero(netSum);
    }
}
