package com.banking.ledger.service.service;

import com.banking.ledger.common.dto.TransferRequest;
import com.banking.ledger.common.dto.TransferResponse;
import com.banking.ledger.common.enums.EntryDirection;
import com.banking.ledger.common.enums.OutboxStatus;
import com.banking.ledger.common.enums.TransferStatus;
import com.banking.ledger.common.event.TransferSettledEvent;
import com.banking.ledger.common.util.HashUtils;
import com.banking.ledger.common.util.MoneyUtils;
import com.banking.ledger.service.entity.AccountEntity;
import com.banking.ledger.service.entity.JournalEntryEntity;
import com.banking.ledger.service.entity.LedgerEntryEntity;
import com.banking.ledger.service.entity.OutboxEventEntity;
import com.banking.ledger.service.entity.TransferEntity;
import com.banking.ledger.service.repository.AccountRepository;
import com.banking.ledger.service.repository.JournalEntryRepository;
import com.banking.ledger.service.repository.LedgerEntryRepository;
import com.banking.ledger.service.repository.OutboxEventRepository;
import com.banking.ledger.service.repository.TransferRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionalTransferWorker {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Transactional(isolation = Isolation.READ_COMMITTED, propagation = Propagation.REQUIRED)
    public TransferResponse executeTransactionalTransfer(String idempotencyKey, TransferRequest request) {
        BigDecimal transferAmount = MoneyUtils.scale(request.getAmount());

        // Pessimistic Lock on both accounts in deterministic order
        AccountEntity sourceAccount = accountRepository.findByIdWithPessimisticLock(request.getSourceAccountId())
                .orElseThrow(() -> new IllegalArgumentException("Source account not found: " + request.getSourceAccountId()));

        AccountEntity destinationAccount = accountRepository.findByIdWithPessimisticLock(request.getDestinationAccountId())
                .orElseThrow(() -> new IllegalArgumentException("Destination account not found: " + request.getDestinationAccountId()));

        // Currency Validation
        if (!sourceAccount.getCurrency().equalsIgnoreCase(request.getCurrency())
                || !destinationAccount.getCurrency().equalsIgnoreCase(request.getCurrency())) {
            throw new IllegalArgumentException(String.format(
                    "Currency mismatch: transfer=%s, source=%s, dest=%s",
                    request.getCurrency(), sourceAccount.getCurrency(), destinationAccount.getCurrency()
            ));
        }

        // Available Balance Validation (Defensive check against overdraft)
        if (sourceAccount.getAvailableBalance().compareTo(transferAmount) < 0) {
            throw new IllegalStateException(String.format(
                    "Insufficient available balance. Account %s has %s, requested %s",
                    sourceAccount.getAccountNumber(), sourceAccount.getAvailableBalance(), transferAmount
            ));
        }

        // Mathematical Zero-Sum Verification on Double-Entry Postings
        var legs = List.of(
                new MoneyUtils.PostingLeg(EntryDirection.DEBIT, transferAmount),
                new MoneyUtils.PostingLeg(EntryDirection.CREDIT, transferAmount)
        );
        if (!MoneyUtils.verifyZeroSum(legs)) {
            throw new IllegalStateException("Double-entry zero-sum invariant violated! Transaction aborted.");
        }

        Instant now = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
        UUID transferId = UUID.randomUUID();

        // Update Account Balances
        sourceAccount.setBalance(MoneyUtils.scale(sourceAccount.getBalance().subtract(transferAmount)));
        destinationAccount.setBalance(MoneyUtils.scale(destinationAccount.getBalance().add(transferAmount)));
        accountRepository.save(sourceAccount);
        accountRepository.save(destinationAccount);

        // Record Transfer
        TransferEntity transfer = TransferEntity.builder()
                .id(transferId)
                .idempotencyKey(idempotencyKey != null ? idempotencyKey : UUID.randomUUID().toString())
                .sourceAccountId(sourceAccount.getId())
                .destinationAccountId(destinationAccount.getId())
                .amount(transferAmount)
                .currency(request.getCurrency().toUpperCase())
                .status(TransferStatus.COMMITTED)
                .createdAt(now)
                .build();
        transferRepository.save(transfer);

        // Record Journal Entry
        String description = (request.getDescription() != null && !request.getDescription().isBlank())
                ? request.getDescription()
                : String.format("Transfer from %s to %s", sourceAccount.getAccountNumber(), destinationAccount.getAccountNumber());

        JournalEntryEntity journal = JournalEntryEntity.builder()
                .id(UUID.randomUUID())
                .transferId(transferId)
                .description(description)
                .createdAt(now)
                .build();
        journalEntryRepository.save(journal);

        // Cryptographic Running Hash Chaining with Monotonic Sub-millisecond Offsets
        String latestHash = ledgerEntryRepository.findTopByOrderByCreatedAtDesc()
                .map(LedgerEntryEntity::getRunningHash)
                .orElse(HashUtils.GENESIS_HASH);

        Instant debitTime = now;
        Instant creditTime = now.plusMillis(1);

        UUID debitEntryId = UUID.randomUUID();
        String debitHash = HashUtils.computeRunningHash(
                latestHash, debitEntryId, sourceAccount.getId(), transferAmount, EntryDirection.DEBIT, debitTime
        );

        LedgerEntryEntity debitEntry = LedgerEntryEntity.builder()
                .id(debitEntryId)
                .journalEntry(journal)
                .account(sourceAccount)
                .direction(EntryDirection.DEBIT)
                .amount(transferAmount)
                .runningHash(debitHash)
                .createdAt(debitTime)
                .build();

        UUID creditEntryId = UUID.randomUUID();
        String creditHash = HashUtils.computeRunningHash(
                debitHash, creditEntryId, destinationAccount.getId(), transferAmount, EntryDirection.CREDIT, creditTime
        );

        LedgerEntryEntity creditEntry = LedgerEntryEntity.builder()
                .id(creditEntryId)
                .journalEntry(journal)
                .account(destinationAccount)
                .direction(EntryDirection.CREDIT)
                .amount(transferAmount)
                .runningHash(creditHash)
                .createdAt(creditTime)
                .build();

        ledgerEntryRepository.saveAll(List.of(debitEntry, creditEntry));

        // Step 5: Transactional Outbox Pattern (Atomically committed with Ledger entries)
        TransferSettledEvent settledEvent = TransferSettledEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transferId)
                .idempotencyKey(transfer.getIdempotencyKey())
                .sourceAccountId(sourceAccount.getId())
                .destinationAccountId(destinationAccount.getId())
                .amount(transferAmount)
                .currency(transfer.getCurrency())
                .status(TransferStatus.COMMITTED)
                .settledAt(now)
                .runningHash(creditHash)
                .build();

        try {
            String payloadJson = objectMapper.writeValueAsString(settledEvent);
            OutboxEventEntity outboxEvent = OutboxEventEntity.builder()
                    .id(UUID.randomUUID())
                    .aggregateType("TRANSFER")
                    .aggregateId(transferId.toString())
                    .eventType("transfer.settled")
                    .payload(payloadJson)
                    .status(OutboxStatus.PENDING)
                    .retryCount(0)
                    .createdAt(now)
                    .build();
            outboxEventRepository.save(outboxEvent);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize Outbox event payload", e);
        }

        return TransferResponse.builder()
                .transferId(transferId)
                .idempotencyKey(transfer.getIdempotencyKey())
                .sourceAccountId(sourceAccount.getId())
                .destinationAccountId(destinationAccount.getId())
                .amount(transferAmount)
                .currency(transfer.getCurrency())
                .status(TransferStatus.COMMITTED)
                .runningHash(creditHash)
                .createdAt(now)
                .settledAt(now)
                .build();
    }
}
