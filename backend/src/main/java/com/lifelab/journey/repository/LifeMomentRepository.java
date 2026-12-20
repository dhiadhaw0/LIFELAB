package com.lifelab.journey.repository;

import com.lifelab.journey.entity.LifeMoment;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LifeMomentRepository extends JpaRepository<LifeMoment, UUID> {

    Optional<LifeMoment> findByIdAndOwnerId(UUID id, UUID ownerId);

    @Query("""
            select m from LifeMoment m
             where m.ownerId = :owner and m.momentDate between :from and :to
             order by m.momentDate desc, m.createdAt desc, m.id desc
            """)
    List<LifeMoment> between(@Param("owner") UUID owner, @Param("from") LocalDate from, @Param("to") LocalDate to, Pageable page);

    @Query("select count(m) from LifeMoment m where m.ownerId = :owner and m.momentDate between :from and :to")
    long countBetween(@Param("owner") UUID owner, @Param("from") LocalDate from, @Param("to") LocalDate to);

    long countByOwnerId(UUID ownerId);
}
