package com.banking.ledger.notification.service;

import com.banking.ledger.common.event.TransferSettledEvent;
import com.banking.ledger.notification.entity.AuditLogEntity;
import com.banking.ledger.notification.entity.InboxEventEntity;
import com.banking.ledger.notification.repository.AuditLogRepository;
import com.banking.ledger.notification.repository.InboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDispatcherService {

    private final InboxEventRepository inboxEventRepository;
    private final AuditLogRepository auditLogRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Transactional Inbox pattern guarantees idempotent event processing
     * even when Kafka delivers duplicate messages.
     */
    @Transactional
    public boolean processSettledTransfer(TransferSettledEvent event) {
        if (event == null || event.getEventId() == null) {
            log.warn("Discarding malformed null/empty event");
            return false;
        }

        // Deduplication check
        if (inboxEventRepository.existsByEventId(event.getEventId())) {
            log.info("Duplicate event ignored by Transactional Inbox: {}", event.getEventId());
            return false;
        }

        try {
            String payloadJson = objectMapper.writeValueAsString(event);

            // Step 1: Record in Inbox table
            InboxEventEntity inboxEntry = InboxEventEntity.builder()
                    .eventId(event.getEventId())
                    .eventType("transfer.settled")
                    .aggregateId(event.getTransferId().toString())
                    .payload(payloadJson)
                    .build();
            inboxEventRepository.save(inboxEntry);

            // Step 2: Record in Audit Log
            String summary = String.format("Transfer %s settled: %s %s from Account %s to Account %s",
                    event.getTransferId(), event.getAmount(), event.getCurrency(),
                    event.getSourceAccountId(), event.getDestinationAccountId());

            AuditLogEntity auditLog = AuditLogEntity.builder()
                    .id(UUID.randomUUID())
                    .eventId(event.getEventId())
                    .eventType("transfer.settled")
                    .summary(summary)
                    .runningHash(event.getRunningHash())
                    .build();
            auditLogRepository.save(auditLog);

            // Step 3: Real-Time WebSocket Push (STOMP)
            // Push to source account channel
            String sourceChannel = "/topic/accounts/" + event.getSourceAccountId() + "/transactions";
            messagingTemplate.convertAndSend(sourceChannel, event);

            // Push to destination account channel
            String destChannel = "/topic/accounts/" + event.getDestinationAccountId() + "/transactions";
            messagingTemplate.convertAndSend(destChannel, event);

            // Push to global live stream for auditor & dashboard ticker
            messagingTemplate.convertAndSend("/topic/transactions", event);

            log.info("Dispatched real-time transaction notification for transfer: {}", event.getTransferId());
            return true;

        } catch (Exception e) {
            log.error("Failed to process settled transfer event: {}", event.getEventId(), e);
            throw new RuntimeException("Inbox processing failed", e);
        }
    }
}
