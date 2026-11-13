package com.banking.ledger.service.service;

import com.banking.ledger.common.dto.TransferRequest;
import com.banking.ledger.common.dto.TransferResponse;
import com.banking.ledger.common.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LedgerEngine {

    private final RedissonDistributedLockService distributedLockService;
    private final IdempotencyService idempotencyService;
    private final TransactionalTransferWorker transactionalWorker;

    /**
     * Executes an end-to-end atomic funds transfer between two accounts under
     * layered concurrency control (Redisson distributed lock + PostgreSQL row-level lock)
     * and strict double-entry accounting rules with Transactional Outbox persistence.
     */
    public TransferResponse executeTransfer(String idempotencyKey, TransferRequest request) {
        // Step 1: Idempotency Pre-Check
        Optional<TransferResponse> cached = idempotencyService.getCachedResponse(idempotencyKey, request);
        if (cached.isPresent()) {
            log.info("Returning cached response for idempotency key: {}", idempotencyKey);
            return cached.get();
        }

        // Validate basic constraints
        if (request.getSourceAccountId().equals(request.getDestinationAccountId())) {
            throw new IllegalArgumentException("Source and destination accounts must be distinct");
        }
        if (!MoneyUtils.isPositive(request.getAmount())) {
            throw new IllegalArgumentException("Transfer amount must be strictly greater than zero");
        }

        idempotencyService.recordProcessing(idempotencyKey, request);

        // Step 2: Layer 1 Concurrency Control - Distributed Lock with Deadlock-Free Ordering
        try (AutoCloseable lock = distributedLockService.acquireDualAccountLock(
                request.getSourceAccountId(),
                request.getDestinationAccountId(),
                5000,
                10000
        )) {
            // Step 3: Layer 2 & 3 Concurrency Control - ACID DB Transaction with Pessimistic Row Locks
            TransferResponse response = transactionalWorker.executeTransactionalTransfer(idempotencyKey, request);

            // Step 4: Record Completed Response in Idempotency Store
            idempotencyService.recordCompleted(idempotencyKey, response);
            return response;

        } catch (Exception e) {
            log.error("Failed to execute transfer for idempotency key: {}", idempotencyKey, e);
            throw (e instanceof RuntimeException re) ? re : new RuntimeException(e);
        }
    }
}
