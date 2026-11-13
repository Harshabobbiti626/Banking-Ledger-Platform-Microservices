package com.banking.ledger.service.service;

import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
@Service
public class RedissonDistributedLockService {

    private final RedissonClient redissonClient;
    private final ConcurrentHashMap<String, ReentrantLock> localLockMap = new ConcurrentHashMap<>();

    public RedissonDistributedLockService(@Autowired(required = false) RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
        if (redissonClient == null) {
            log.warn("RedissonClient bean not found; running with in-memory ReentrantLock fallback");
        }
    }

    /**
     * Acquires locks on two accounts in deterministic lexicographical order.
     * This eliminates distributed deadlocks caused by inverted lock acquisition.
     */
    public AutoCloseable acquireDualAccountLock(UUID accountA, UUID accountB, long waitTimeoutMs, long leaseTimeoutMs) {
        if (accountA.equals(accountB)) {
            throw new IllegalArgumentException("Cannot lock the same account twice in a single transfer");
        }

        UUID firstId = accountA.compareTo(accountB) < 0 ? accountA : accountB;
        UUID secondId = accountA.compareTo(accountB) < 0 ? accountB : accountA;

        String lockKey1 = "lock:account:" + firstId;
        String lockKey2 = "lock:account:" + secondId;

        if (redissonClient != null) {
            try {
                RLock lock1 = redissonClient.getLock(lockKey1);
                RLock lock2 = redissonClient.getLock(lockKey2);

                if (lock1 != null && lock2 != null) {
                    boolean acquired1 = lock1.tryLock(waitTimeoutMs, leaseTimeoutMs, TimeUnit.MILLISECONDS);
                    if (!acquired1) {
                        throw new IllegalStateException("Timeout waiting for lock on account: " + firstId);
                    }

                    boolean acquired2 = lock2.tryLock(waitTimeoutMs, leaseTimeoutMs, TimeUnit.MILLISECONDS);
                    if (!acquired2) {
                        lock1.unlock();
                        throw new IllegalStateException("Timeout waiting for lock on account: " + secondId);
                    }

                    return () -> {
                        try {
                            if (lock2.isHeldByCurrentThread()) {
                                lock2.unlock();
                            }
                        } finally {
                            if (lock1.isHeldByCurrentThread()) {
                                lock1.unlock();
                            }
                        }
                    };
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while acquiring distributed account locks", e);
            } catch (Exception e) {
                log.warn("Redisson lock failed ({}); falling back to in-memory reentrant lock", e.getMessage());
            }
        }

        // Local in-memory fallback
        return acquireLocalLock(lockKey1, lockKey2, firstId, secondId, waitTimeoutMs);
    }

    private AutoCloseable acquireLocalLock(String lockKey1, String lockKey2, UUID firstId, UUID secondId, long waitTimeoutMs) {
        ReentrantLock local1 = localLockMap.computeIfAbsent(lockKey1, k -> new ReentrantLock());
        ReentrantLock local2 = localLockMap.computeIfAbsent(lockKey2, k -> new ReentrantLock());

        try {
            boolean acquired1 = local1.tryLock(waitTimeoutMs, TimeUnit.MILLISECONDS);
            if (!acquired1) {
                throw new IllegalStateException("Local lock timeout on account: " + firstId);
            }

            boolean acquired2 = local2.tryLock(waitTimeoutMs, TimeUnit.MILLISECONDS);
            if (!acquired2) {
                local1.unlock();
                throw new IllegalStateException("Local lock timeout on account: " + secondId);
            }

            return () -> {
                try {
                    if (local2.isHeldByCurrentThread()) {
                        local2.unlock();
                    }
                } finally {
                    if (local1.isHeldByCurrentThread()) {
                        local1.unlock();
                    }
                }
            };
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while acquiring local locks", e);
        }
    }
}
