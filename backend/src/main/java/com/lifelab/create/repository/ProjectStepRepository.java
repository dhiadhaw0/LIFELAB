package com.lifelab.create.repository;

import com.lifelab.create.entity.ProjectStep;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectStepRepository extends JpaRepository<ProjectStep, UUID> {

    List<ProjectStep> findAllByProjectIdOrderByPositionAscCreatedAtAsc(UUID projectId);

    Optional<ProjectStep> findByIdAndProjectIdAndOwnerId(UUID id, UUID projectId, UUID ownerId);

    long countByProjectId(UUID projectId);

    long countByProjectIdAndDoneTrue(UUID projectId);

    @Query("select coalesce(max(s.position), -1) from ProjectStep s where s.projectId = :project")
    int maxPosition(@Param("project") UUID project);

    @Query("select s.projectId as projectId, count(s) as total, sum(case when s.done = true then 1 else 0 end) as done "
            + "from ProjectStep s where s.projectId in :ids group by s.projectId")
    List<StepCounts> countsFor(@Param("ids") Collection<UUID> ids);

    interface StepCounts {
        UUID getProjectId();

        long getTotal();

        long getDone();
    }
}
