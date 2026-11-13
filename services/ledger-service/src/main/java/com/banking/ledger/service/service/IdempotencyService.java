package com.banking.ledger.service.service;

import com.banking.ledger.common.dto.TransferRequest;
import com.banking.ledger.common.dto.TransferResponse;
import com.banking.ledger.common.util.HashUtils;
import com.banking.ledger.service.entity.IdempotencyRecordEntity;
import com.banking.ledger.service.repository.IdempotencyRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public Optional<TransferResponse> getCachedResponse(String idempotencyKey, TransferRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return Optional.empty();
        }

        Optional<IdempotencyRecordEntity> recordOpt = idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey);
        if (recordOpt.isEmpty()) {
            return Optional.empty();
        }

        IdempotencyRecordEntity record = recordOpt.get();
        String currentRequestHash = computeRequestHash(request);

        if (!record.getRequestHash().equals(currentRequestHash)) {
            throw new IllegalArgumentException("Idempotency key reused with different transfer parameters");
        }

        if ("PROCESSING".equalsIgnoreCase(record.getStatus())) {
            throw new IllegalStateException("A transfer with this idempotency key is currently processing. Please wait.");
        }

        if ("COMPLETED".equalsIgnoreCase(record.getStatus()) && record.getResponseBody() != null) {
            try {
                return Optional.of(objectMapper.readValue(record.getResponseBody(), TransferResponse.class));
            } catch (Exception e) {
                log.error("Failed to deserialize cached idempotency response", e);
            }
        }

        return Optional.empty();
    }

    @Transactional
    public void recordProcessing(String idempotencyKey, TransferRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return;
        }

        String requestHash = computeRequestHash(request);
        IdempotencyRecordEntity record = IdempotencyRecordEntity.builder()
                .idempotencyKey(idempotencyKey)
                .requestHash(requestHash)
                .status("PROCESSING")
                .build();
        idempotencyRecordRepository.save(record);
    }

    @Transactional
    public void recordCompleted(String idempotencyKey, TransferResponse response) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return;
        }

        idempotencyRecordRepository.findByIdempotencyKey(idempotencyKey).ifPresent(record -> {
            try {
                record.setStatus("COMPLETED");
                record.setResponseBody(objectMapper.writeValueAsString(response));
                idempotencyRecordRepository.save(record);
            } catch (Exception e) {
                log.error("Failed to cache idempotency response", e);
            }
        });
    }

    private String computeRequestHash(TransferRequest req) {
        String data = String.join(":",
                req.getSourceAccountId() != null ? req.getSourceAccountId().toString() : "",
                req.getDestinationAccountId() != null ? req.getDestinationAccountId().toString() : "",
                req.getAmount() != null ? req.getAmount().toPlainString() : "",
                req.getCurrency() != null ? req.getCurrency() : ""
        );
        return HashUtils.sha256Hex(data);
    }
}
