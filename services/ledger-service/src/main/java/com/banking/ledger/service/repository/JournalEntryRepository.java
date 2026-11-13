package com.banking.ledger.service.repository;

import com.banking.ledger.service.entity.JournalEntryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JournalEntryRepository extends JpaRepository<JournalEntryEntity, UUID> {
    Optional<JournalEntryEntity> findByTransferId(UUID transferId);
}
