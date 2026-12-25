package com.electrofurniture.retail.accounting.repository;

import com.electrofurniture.retail.accounting.domain.JournalEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {
    Optional<JournalEntry> findByEntryNumber(String entryNumber);
    Optional<JournalEntry> findBySourceDocument(String sourceDocument);
    List<JournalEntry> findByEntryDateBetweenOrderByEntryDateDesc(LocalDate start, LocalDate end);
}
