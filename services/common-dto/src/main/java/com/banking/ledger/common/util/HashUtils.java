package com.banking.ledger.common.util;

import com.banking.ledger.common.enums.EntryDirection;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

public final class HashUtils {

    public static final String GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000";

    private HashUtils() {
        // Utility class
    }

    public static String computeRunningHash(
            String previousHash,
            UUID entryId,
            UUID accountId,
            BigDecimal amount,
            EntryDirection direction,
            Instant timestamp
    ) {
        String prev = (previousHash == null || previousHash.isBlank()) ? GENESIS_HASH : previousHash;
        String rawData = String.join(":",
                prev,
                entryId != null ? entryId.toString() : "",
                accountId != null ? accountId.toString() : "",
                amount != null ? MoneyUtils.format(amount) : "0.0000",
                direction != null ? direction.name() : "",
                timestamp != null ? timestamp.toString() : ""
        );

        return sha256Hex(rawData);
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available in current JVM", e);
        }
    }
}
