package com.lifelab.grow.repository;

import com.lifelab.grow.entity.GoalMilestone;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GoalMilestoneRepository extends JpaRepository<GoalMilestone, UUID> {

    List<GoalMilestone> findAllByGoalIdOrderByPosition(UUID goalId);

    Optional<GoalMilestone> findByIdAndGoalIdAndOwnerId(UUID id, UUID goalId, UUID ownerId);

    long countByGoalId(UUID goalId);

    @Query("select coalesce(max(m.position), -1) from GoalMilestone m where m.goalId = :goal")
    int maxPosition(@Param("goal") UUID goal);

    @Query("select m.goalId as goalId, count(m) as total, sum(case when m.done = true then 1 else 0 end) as done "
            + "from GoalMilestone m where m.goalId in :goals group by m.goalId")
    List<Counts> countsFor(@Param("goals") Collection<UUID> goals);

    interface Counts {
        UUID getGoalId();

        long getTotal();

        long getDone();
    }
}
