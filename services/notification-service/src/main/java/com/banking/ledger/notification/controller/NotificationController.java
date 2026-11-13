package com.banking.ledger.notification.controller;

import com.banking.ledger.common.dto.ApiResponse;
import com.banking.ledger.common.event.TransferSettledEvent;
import com.banking.ledger.notification.entity.AuditLogEntity;
import com.banking.ledger.notification.repository.AuditLogRepository;
import com.banking.ledger.notification.service.NotificationDispatcherService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final AuditLogRepository auditLogRepository;
    private final NotificationDispatcherService notificationDispatcherService;

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<List<AuditLogEntity>>> getAuditLogs(
            @RequestParam(value = "limit", defaultValue = "50") int limit
    ) {
        List<AuditLogEntity> logs = auditLogRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(0, limit)
        ).getContent();
        return ResponseEntity.ok(ApiResponse.ok(logs));
    }

    @PostMapping("/simulate-event")
    public ResponseEntity<ApiResponse<Boolean>> simulateTransferEvent(@RequestBody TransferSettledEvent event) {
        boolean processed = notificationDispatcherService.processSettledTransfer(event);
        return ResponseEntity.ok(ApiResponse.ok(processed));
    }
}
