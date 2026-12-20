package com.lifelab.create.repository;

import com.lifelab.create.entity.ProjectMaterial;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMaterialRepository extends JpaRepository<ProjectMaterial, UUID> {

    List<ProjectMaterial> findAllByProjectIdOrderByCreatedAtAscIdAsc(UUID projectId);

    Optional<ProjectMaterial> findByIdAndProjectIdAndOwnerId(UUID id, UUID projectId, UUID ownerId);

    long countByProjectId(UUID projectId);
}
