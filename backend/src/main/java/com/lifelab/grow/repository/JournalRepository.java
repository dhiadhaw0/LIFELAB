package com.lifelab.grow.repository;

import org.springframework.data.domain.Pageable;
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

    @Query("""
            select e.id as id, e.title as title, e.content as content, e.entryDate as entryDate
              from JournalEntry e
             where e.ownerId = :owner and e.kind = com.lifelab.grow.model.JournalKind.ACHIEVEMENT
               and e.entryDate between :from and :to
             order by e.entryDate desc, e.createdAt desc, e.id desc
            """)
    List<WinRow> winsBetween(@Param("owner") UUID owner, @Param("from") java.time.LocalDate from,
            @Param("to") java.time.LocalDate to, org.springframework.data.domain.Pageable page);

    @Query("""
            select count(e) from JournalEntry e
             where e.ownerId = :owner and e.kind = com.lifelab.grow.model.JournalKind.ACHIEVEMENT
               and e.entryDate between :from and :to
            """)
    long countWinsBetween(@Param("owner") UUID owner, @Param("from") java.time.LocalDate from, @Param("to") java.time.LocalDate to);

    interface WinRow {
        UUID getId();

        String getTitle();

        String getContent();

        java.time.LocalDate getEntryDate();
    }

    @Query("""
            select j from JournalEntry j
             where j.ownerId = :owner and (
                   lower(j.title) like :pattern escape '\\' or
                   lower(j.content) like :pattern escape '\\')
             order by j.updatedAt desc, j.id desc
            """)
    List<JournalEntry> searchOwn(@Param("owner") UUID owner, @Param("pattern") String pattern, Pageable pageable);
}
