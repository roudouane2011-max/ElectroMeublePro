package com.electrofurniture.retail.accounting.repository;

import com.electrofurniture.retail.accounting.domain.JournalEntryLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JournalEntryLineRepository extends JpaRepository<JournalEntryLine, Long> {
    List<JournalEntryLine> findByAccountCodeOrderByJournalEntry_EntryDateAsc(String accountCode);
}
