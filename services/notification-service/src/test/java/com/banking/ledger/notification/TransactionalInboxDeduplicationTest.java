package com.banking.ledger.notification;

import com.banking.ledger.notification.entity.InboxEventEntity;
import com.banking.ledger.notification.repository.InboxEventRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("Transactional Inbox Idempotency & Deduplication Suite")
class TransactionalInboxDeduplicationTest {

    @Autowired
    private InboxEventRepository inboxEventRepository;

    @Test
    @DisplayName("Should detect existing event ID and prevent duplicate consumption")
    void shouldDetectDuplicateEventId() {
        UUID eventId = UUID.randomUUID();

        // 1. Initially event should not exist in inbox
        assertFalse(inboxEventRepository.existsByEventId(eventId),
                "New event ID must not exist prior to persistence");

        // 2. Persist event upon first arrival
        InboxEventEntity entity = InboxEventEntity.builder()
                .eventId(eventId)
                .eventType("transfer.settled")
                .aggregateId(UUID.randomUUID().toString())
                .payload("{\"test\": true}")
                .processedAt(Instant.now())
                .build();
        inboxEventRepository.save(entity);

        // 3. Duplicate arrival must be detected
        assertTrue(inboxEventRepository.existsByEventId(eventId),
                "Subsequent message delivery must detect duplicate event in inbox");
    }
}
