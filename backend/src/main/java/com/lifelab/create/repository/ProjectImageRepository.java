package com.lifelab.create.repository;

import com.lifelab.create.entity.ProjectImage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectImageRepository extends JpaRepository<ProjectImage, UUID> {

    List<ProjectImage> findAllByProjectIdOrderByCreatedAtAscIdAsc(UUID projectId);

    Optional<ProjectImage> findByIdAndProjectIdAndOwnerId(UUID id, UUID projectId, UUID ownerId);

    long countByProjectId(UUID projectId);

    boolean existsByFileId(UUID fileId);

    long countByOwnerId(UUID ownerId);

    Page<ProjectImage> findAllByOwnerId(UUID ownerId, Pageable pageable);

    Page<ProjectImage> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId, Pageable pageable);

    Page<ProjectImage> findAllByOwnerIdAndFinalPhotoTrue(UUID ownerId, Pageable pageable);

    Page<ProjectImage> findAllByOwnerIdAndProjectIdAndFinalPhotoTrue(UUID ownerId, UUID projectId, Pageable pageable);
}
