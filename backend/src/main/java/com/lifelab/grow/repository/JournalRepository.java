package com.lifelab.grow.repository;

import com.lifelab.grow.entity.JournalEntry;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JournalRepository extends JpaRepository<JournalEntry, UUID>, JpaSpecificationExecutor<JournalEntry> {

    Optional<JournalEntry> findByIdAndOwnerId(UUID id, UUID ownerId);

    @Query("select j.kind as kind, count(j) as count from JournalEntry j "
            + "where j.ownerId = :owner and j.entryDate >= :from and j.entryDate <= :to group by j.kind")
    List<KindCount> countByKind(@Param("owner") UUID owner, @Param("from") LocalDate from, @Param("to") LocalDate to);

    interface KindCount {
        com.lifelab.grow.model.JournalKind getKind();

        long getCount();
    }
}
