package com.lifelab.grow.repository;

import com.lifelab.grow.entity.Goal;
import com.lifelab.grow.model.GoalStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GoalRepository extends JpaRepository<Goal, UUID> {

    Optional<Goal> findByIdAndOwnerId(UUID id, UUID ownerId);

    Page<Goal> findByOwnerId(UUID ownerId, Pageable pageable);

    Page<Goal> findByOwnerIdAndStatus(UUID ownerId, GoalStatus status, Pageable pageable);

    long countByOwnerIdAndStatus(UUID ownerId, GoalStatus status);

    long countByOwnerIdAndStatusAndAchievedOnGreaterThanEqual(UUID ownerId, GoalStatus status, LocalDate since);

    /** The goals being worked on, most recently touched first. */
    @Query("select g from Goal g where g.ownerId = :owner and g.status = com.lifelab.grow.model.GoalStatus.ACTIVE order by g.updatedAt desc")
    List<Goal> activeFirst(@Param("owner") UUID owner, Pageable page);

    long countByOwnerId(UUID ownerId);
}
