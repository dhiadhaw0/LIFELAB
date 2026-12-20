package com.lifelab.grow.repository;

import com.lifelab.grow.entity.HabitLog;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HabitLogRepository extends JpaRepository<HabitLog, UUID> {

    Optional<HabitLog> findByHabitIdAndLogDate(UUID habitId, LocalDate logDate);

    List<HabitLog> findAllByHabitIdInAndLogDateGreaterThanEqual(Collection<UUID> habitIds, LocalDate from);

    /** Days marked on {@code day} for habits that are still active. */
    @Query("select count(l) from HabitLog l join Habit h on h.id = l.habitId "
            + "where l.ownerId = :owner and l.logDate = :day and h.archived = false")
    long countActiveOn(@Param("owner") UUID owner, @Param("day") LocalDate day);
}
