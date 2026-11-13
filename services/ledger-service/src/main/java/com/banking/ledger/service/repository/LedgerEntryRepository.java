package com.banking.ledger.service.repository;

import com.banking.ledger.service.entity.LedgerEntryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LedgerEntryRepository extends JpaRepository<LedgerEntryEntity, UUID> {

    Optional<LedgerEntryEntity> findTopByOrderByCreatedAtDesc();

    @Query("SELECT e FROM LedgerEntryEntity e WHERE e.account.id = :accountId ORDER BY e.createdAt DESC")
    List<LedgerEntryEntity> findAllByAccountId(@Param("accountId") UUID accountId);

    @Query("SELECT e FROM LedgerEntryEntity e ORDER BY e.createdAt ASC")
    List<LedgerEntryEntity> findAllInChronologicalOrder();

    Page<LedgerEntryEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
