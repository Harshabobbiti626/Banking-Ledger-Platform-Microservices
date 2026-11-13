package com.banking.ledger.service;

import com.banking.ledger.common.dto.TransferRequest;
import com.banking.ledger.common.dto.TransferResponse;
import com.banking.ledger.common.enums.AccountType;
import com.banking.ledger.common.enums.EntryDirection;
import com.banking.ledger.common.enums.TransferStatus;
import com.banking.ledger.common.util.MoneyUtils;
import com.banking.ledger.service.entity.AccountEntity;
import com.banking.ledger.service.entity.LedgerEntryEntity;
import com.banking.ledger.service.entity.OutboxEventEntity;
import com.banking.ledger.service.repository.AccountRepository;
import com.banking.ledger.service.repository.LedgerEntryRepository;
import com.banking.ledger.service.repository.OutboxEventRepository;
import com.banking.ledger.service.service.LedgerEngine;
import com.banking.ledger.service.service.LedgerIntegrityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.redisson.api.RedissonClient;
import org.springframework.boot.test.mock.mockito.MockBean;

@SpringBootTest
@ActiveProfiles("test")
class LedgerEngineIntegrationTest {

    @MockBean
    private RedissonClient redissonClient;

    @Autowired
    private LedgerEngine ledgerEngine;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private LedgerIntegrityService ledgerIntegrityService;

    private AccountEntity accountA;
    private AccountEntity accountB;

    @BeforeEach
    void setup() {
        accountA = accountRepository.save(AccountEntity.builder()
                .id(UUID.randomUUID())
                .accountNumber("ACT-TEST-A-" + UUID.randomUUID().toString().substring(0, 6))
                .userId(UUID.randomUUID())
                .type(AccountType.LIABILITY)
                .currency("USD")
                .balance(new BigDecimal("1000.0000"))
                .reservedBalance(MoneyUtils.ZERO)
                .build());

        accountB = accountRepository.save(AccountEntity.builder()
                .id(UUID.randomUUID())
                .accountNumber("ACT-TEST-B-" + UUID.randomUUID().toString().substring(0, 6))
                .userId(UUID.randomUUID())
                .type(AccountType.LIABILITY)
                .currency("USD")
                .balance(new BigDecimal("500.0000"))
                .reservedBalance(MoneyUtils.ZERO)
                .build());
    }

    @Test
    @DisplayName("US-01: Double-Entry transfer updates balances, writes paired ledger entries and emits outbox event")
    void testSuccessfulAtomicTransfer() {
        String idempotencyKey = "idem-" + UUID.randomUUID();
        TransferRequest request = TransferRequest.builder()
                .sourceAccountId(accountA.getId())
                .destinationAccountId(accountB.getId())
                .amount(new BigDecimal("250.0000"))
                .currency("USD")
                .description("Test transfer A to B")
                .build();

        TransferResponse response = ledgerEngine.executeTransfer(idempotencyKey, request);

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(TransferStatus.COMMITTED);
        assertThat(response.getAmount()).isEqualByComparingTo("250.0000");
        assertThat(response.getRunningHash()).isNotEmpty();

        // Verify updated account balances
        AccountEntity updatedA = accountRepository.findById(accountA.getId()).orElseThrow();
        AccountEntity updatedB = accountRepository.findById(accountB.getId()).orElseThrow();
        assertThat(updatedA.getBalance()).isEqualByComparingTo("750.0000");
        assertThat(updatedB.getBalance()).isEqualByComparingTo("750.0000");

        // Verify paired ledger entries (Debit source, Credit dest)
        List<LedgerEntryEntity> entriesA = ledgerEntryRepository.findAllByAccountId(accountA.getId());
        List<LedgerEntryEntity> entriesB = ledgerEntryRepository.findAllByAccountId(accountB.getId());
        assertThat(entriesA).isNotEmpty();
        assertThat(entriesB).isNotEmpty();
        assertThat(entriesA.get(0).getDirection()).isEqualTo(EntryDirection.DEBIT);
        assertThat(entriesB.get(0).getDirection()).isEqualTo(EntryDirection.CREDIT);

        // Verify Outbox Event created
        List<OutboxEventEntity> outbox = outboxEventRepository.findAll();
        assertThat(outbox).anyMatch(e -> e.getAggregateId().equals(response.getTransferId().toString()));

        // Verify Cryptographic Hash Chain Integrity
        LedgerIntegrityService.IntegrityVerificationReport report = ledgerIntegrityService.verifyLedgerIntegrity();
        assertThat(report.isValid()).isTrue();
        assertThat(report.isTrialBalanceBalanced()).isTrue();
    }

    @Test
    @DisplayName("US-01: Transfer is rejected when source account has insufficient available balance")
    void testInsufficientBalanceRejection() {
        String idempotencyKey = "idem-insufficient-" + UUID.randomUUID();
        TransferRequest request = TransferRequest.builder()
                .sourceAccountId(accountA.getId())
                .destinationAccountId(accountB.getId())
                .amount(new BigDecimal("1500.0000"))
                .currency("USD")
                .build();

        assertThatThrownBy(() -> ledgerEngine.executeTransfer(idempotencyKey, request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient available balance");

        // Verify balances untouched
        AccountEntity untouchedA = accountRepository.findById(accountA.getId()).orElseThrow();
        assertThat(untouchedA.getBalance()).isEqualByComparingTo("1000.0000");
    }

    @Test
    @DisplayName("US-02: Idempotent transfer request with same key returns cached response without duplicate debit")
    void testIdempotencyDeduplication() {
        String idempotencyKey = "idem-dup-" + UUID.randomUUID();
        TransferRequest request = TransferRequest.builder()
                .sourceAccountId(accountA.getId())
                .destinationAccountId(accountB.getId())
                .amount(new BigDecimal("100.0000"))
                .currency("USD")
                .build();

        TransferResponse firstCall = ledgerEngine.executeTransfer(idempotencyKey, request);
        TransferResponse secondCall = ledgerEngine.executeTransfer(idempotencyKey, request);

        assertThat(firstCall.getTransferId()).isEqualTo(secondCall.getTransferId());

        AccountEntity updatedA = accountRepository.findById(accountA.getId()).orElseThrow();
        // Balance debited only once ($1000 - $100 = $900, NOT $800)
        assertThat(updatedA.getBalance()).isEqualByComparingTo("900.0000");
    }
}
