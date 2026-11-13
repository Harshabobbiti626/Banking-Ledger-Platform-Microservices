package com.banking.ledger.common.dto;

import com.banking.ledger.common.enums.AccountType;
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
public class AccountSummaryDto {
    private UUID id;
    private String accountNumber;
    private UUID userId;
    private AccountType type;
    private String currency;
    private BigDecimal balance;
    private BigDecimal reservedBalance;
    private BigDecimal availableBalance;
    private Long version;
    private Instant createdAt;
}
