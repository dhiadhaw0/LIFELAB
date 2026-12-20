package com.lifelab.grow.repository;

import com.lifelab.grow.entity.Habit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HabitRepository extends JpaRepository<Habit, UUID> {

    Optional<Habit> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<Habit> findAllByOwnerIdAndArchivedOrderByCreatedAtAscIdAsc(UUID ownerId, boolean archived);

    long countByOwnerId(UUID ownerId);

    long countByOwnerIdAndArchivedFalse(UUID ownerId);
}
