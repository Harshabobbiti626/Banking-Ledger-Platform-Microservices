package com.banking.ledger.notification.consumer;

import com.banking.ledger.common.event.TransferSettledEvent;
import com.banking.ledger.notification.service.NotificationDispatcherService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransferKafkaConsumer {

    private final NotificationDispatcherService notificationDispatcherService;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "transfer.settled",
            groupId = "${spring.kafka.consumer.group-id:notification-audit-group}",
            autoStartup = "${notification.kafka.enabled:true}"
    )
    public void onTransferSettled(String payload) {
        try {
            log.info("Received Kafka event on topic 'transfer.settled'");
            TransferSettledEvent event = objectMapper.readValue(payload, TransferSettledEvent.class);
            notificationDispatcherService.processSettledTransfer(event);
        } catch (Exception e) {
            log.error("Failed to parse and handle Kafka transfer.settled payload", e);
        }
    }
}
