package com.banking.ledger.common.dto;

import com.banking.ledger.common.enums.EntryDirection;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LedgerEntryDto {
    private UUID id;
    private UUID journalEntryId;
    private UUID transferId;
    private UUID accountId;
    private String accountNumber;
    private EntryDirection direction;
    private BigDecimal amount;
    private String runningHash;
    private Instant createdAt;
}
