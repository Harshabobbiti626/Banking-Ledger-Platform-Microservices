package com.banking.ledger.notification;

import com.banking.ledger.common.enums.TransferStatus;
import com.banking.ledger.common.event.TransferSettledEvent;
import com.banking.ledger.notification.entity.AuditLogEntity;
import com.banking.ledger.notification.repository.AuditLogRepository;
import com.banking.ledger.notification.repository.InboxEventRepository;
import com.banking.ledger.notification.service.NotificationDispatcherService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class NotificationServiceIntegrationTest {

    @Autowired
    private NotificationDispatcherService dispatcherService;

    @Autowired
    private InboxEventRepository inboxEventRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @MockBean
    private SimpMessagingTemplate messagingTemplate;

    @Test
    @DisplayName("US-03/04: Idempotent Consumer & Inbox Pattern processes event once and rejects duplicates")
    void testInboxDeduplicationAndWebSocketPush() {
        UUID eventId = UUID.randomUUID();
        UUID transferId = UUID.randomUUID();
        UUID sourceAccount = UUID.randomUUID();
        UUID destAccount = UUID.randomUUID();

        TransferSettledEvent event = TransferSettledEvent.builder()
                .eventId(eventId)
                .transferId(transferId)
                .idempotencyKey("idem-" + UUID.randomUUID())
                .sourceAccountId(sourceAccount)
                .destinationAccountId(destAccount)
                .amount(new BigDecimal("150.0000"))
                .currency("USD")
                .status(TransferStatus.COMMITTED)
                .runningHash("testhash123456789")
                .settledAt(Instant.now())
                .build();

        // First attempt - should process and push WebSocket
        boolean firstProcessed = dispatcherService.processSettledTransfer(event);
        assertThat(firstProcessed).isTrue();
        assertThat(inboxEventRepository.existsByEventId(eventId)).isTrue();

        // Verify WebSocket push called 3 times (source, dest, global)
        verify(messagingTemplate, times(3)).convertAndSend(anyString(), any(Object.class));

        // Second attempt with duplicate eventId - should be cleanly ignored by Inbox
        boolean secondProcessed = dispatcherService.processSettledTransfer(event);
        assertThat(secondProcessed).isFalse();

        // Verify no duplicate audit logs created
        List<AuditLogEntity> logs = auditLogRepository.findAll();
        long eventAuditCount = logs.stream().filter(l -> l.getEventId().equals(eventId)).count();
        assertThat(eventAuditCount).isEqualTo(1L);
    }
}
