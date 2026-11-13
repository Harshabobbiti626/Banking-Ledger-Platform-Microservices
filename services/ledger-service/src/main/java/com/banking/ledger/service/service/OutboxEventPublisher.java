package com.banking.ledger.service.service;

import com.banking.ledger.common.enums.OutboxStatus;
import com.banking.ledger.service.entity.OutboxEventEntity;
import com.banking.ledger.service.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxEventPublisher {

    private final OutboxEventRepository outboxEventRepository;

    @Autowired(required = false)
    private KafkaTemplate<String, String> kafkaTemplate;

    private static final int MAX_RETRIES = 5;

    @Scheduled(fixedDelayString = "${ledger.outbox.poll-interval-ms:500}")
    @Transactional
    public void publishPendingOutboxEvents() {
        List<OutboxEventEntity> pendingEvents = outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        if (pendingEvents.isEmpty()) {
            return;
        }

        log.debug("Found {} pending outbox events for dispatch", pendingEvents.size());

        for (OutboxEventEntity event : pendingEvents) {
            try {
                if (kafkaTemplate != null) {
                    kafkaTemplate.send(event.getEventType(), event.getAggregateId(), event.getPayload())
                            .whenComplete((result, ex) -> {
                                if (ex == null) {
                                    markEventPublished(event.getId());
                                } else {
                                    handlePublishFailure(event.getId(), ex.getMessage());
                                }
                            });
                } else {
                    // Direct dispatch simulation for standalone environments without Kafka
                    log.info("[Standalone Mock] Published outbox event {} of type {}", event.getId(), event.getEventType());
                    markEventPublished(event.getId());
                }
            } catch (Exception e) {
                handlePublishFailure(event.getId(), e.getMessage());
            }
        }
    }

    @Transactional
    public void markEventPublished(java.util.UUID eventId) {
        outboxEventRepository.findById(eventId).ifPresent(event -> {
            event.setStatus(OutboxStatus.PUBLISHED);
            event.setPublishedAt(Instant.now());
            outboxEventRepository.save(event);
            log.debug("Successfully published outbox event: {}", eventId);
        });
    }

    @Transactional
    public void handlePublishFailure(java.util.UUID eventId, String reason) {
        outboxEventRepository.findById(eventId).ifPresent(event -> {
            int currentRetry = event.getRetryCount() + 1;
            event.setRetryCount(currentRetry);
            if (currentRetry >= MAX_RETRIES) {
                event.setStatus(OutboxStatus.FAILED);
                log.error("Outbox event {} exceeded max retries. Marked as FAILED: {}", eventId, reason);
            } else {
                log.warn("Retry {}/{} for outbox event {}: {}", currentRetry, MAX_RETRIES, eventId, reason);
            }
            outboxEventRepository.save(event);
        });
    }
}
