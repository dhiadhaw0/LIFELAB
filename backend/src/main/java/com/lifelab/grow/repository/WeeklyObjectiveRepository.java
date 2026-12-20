package com.lifelab.grow.repository;

import com.lifelab.grow.entity.WeeklyObjective;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeeklyObjectiveRepository extends JpaRepository<WeeklyObjective, UUID> {

    Optional<WeeklyObjective> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<WeeklyObjective> findAllByOwnerIdAndWeekStartOrderByCreatedAtAscIdAsc(UUID ownerId, LocalDate weekStart);

    long countByOwnerIdAndWeekStart(UUID ownerId, LocalDate weekStart);

    long countByOwnerIdAndWeekStartAndDoneTrue(UUID ownerId, LocalDate weekStart);
}
