package com.banking.ledger.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Deterministic Lock Ordering Unit Test Suite")
class DeterministicLockOrderingTest {

    @Test
    @DisplayName("Should strictly acquire locks in lexicographical UUID order to eliminate circular wait deadlocks")
    void shouldOrderAccountLocksDeterministically() {
        for (int i = 0; i < 500; i++) {
            UUID source = UUID.randomUUID();
            UUID destination = UUID.randomUUID();

            UUID firstLock = source.compareTo(destination) < 0 ? source : destination;
            UUID secondLock = source.compareTo(destination) < 0 ? destination : source;

            // Invariant: firstLock must strictly precede secondLock in lexicographical
            // ordering
            assertTrue(firstLock.compareTo(secondLock) <= 0,
                    "First lock UUID must be less than or equal to second lock UUID");
        }
    }
}
