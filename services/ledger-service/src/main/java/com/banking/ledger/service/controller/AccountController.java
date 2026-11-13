package com.banking.ledger.service.controller;

import com.banking.ledger.common.dto.AccountSummaryDto;
import com.banking.ledger.common.dto.ApiResponse;
import com.banking.ledger.common.dto.LedgerEntryDto;
import com.banking.ledger.service.entity.AccountEntity;
import com.banking.ledger.service.entity.LedgerEntryEntity;
import com.banking.ledger.service.repository.AccountRepository;
import com.banking.ledger.service.repository.LedgerEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountRepository accountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<List<AccountSummaryDto>>> listAccounts(
            @RequestParam(value = "userId", required = false) UUID userId
    ) {
        List<AccountEntity> entities = (userId != null)
                ? accountRepository.findAllByUserId(userId)
                : accountRepository.findAll();

        List<AccountSummaryDto> dtos = entities.stream()
                .map(this::toDto)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.ok(dtos));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AccountSummaryDto>> getAccountById(@PathVariable UUID id) {
        return accountRepository.findById(id)
                .map(this::toDto)
                .map(ApiResponse::ok)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/entries")
    public ResponseEntity<ApiResponse<List<LedgerEntryDto>>> getAccountLedgerEntries(@PathVariable UUID id) {
        List<LedgerEntryEntity> entries = ledgerEntryRepository.findAllByAccountId(id);
        List<LedgerEntryDto> dtos = entries.stream()
                .map(e -> LedgerEntryDto.builder()
                        .id(e.getId())
                        .journalEntryId(e.getJournalEntry().getId())
                        .transferId(e.getJournalEntry().getTransferId())
                        .accountId(e.getAccount().getId())
                        .accountNumber(e.getAccount().getAccountNumber())
                        .direction(e.getDirection())
                        .amount(e.getAmount())
                        .runningHash(e.getRunningHash())
                        .createdAt(e.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.ok(dtos));
    }

    private AccountSummaryDto toDto(AccountEntity entity) {
        return AccountSummaryDto.builder()
                .id(entity.getId())
                .accountNumber(entity.getAccountNumber())
                .userId(entity.getUserId())
                .type(entity.getType())
                .currency(entity.getCurrency())
                .balance(entity.getBalance())
                .reservedBalance(entity.getReservedBalance())
                .availableBalance(entity.getAvailableBalance())
                .version(entity.getVersion())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
