package com.lifelab.explore.repository;

import com.lifelab.explore.entity.ExperienceImage;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExperienceImageRepository extends JpaRepository<ExperienceImage, UUID> {

    /** The cover first (if flagged), then in the order the photos were added. */
    @Query("select i from ExperienceImage i where i.experienceId = :experience order by i.cover desc, i.createdAt asc, i.id asc")
    List<ExperienceImage> findAllInOrder(@Param("experience") UUID experience);

    @Query("select i.experienceId as experienceId, i.fileId as fileId from ExperienceImage i where i.experienceId in :ids "
            + "order by i.cover desc, i.createdAt asc, i.id asc")
    List<CoverRow> coversFor(@Param("ids") Collection<UUID> ids);

    Optional<ExperienceImage> findByIdAndExperienceIdAndOwnerId(UUID id, UUID experienceId, UUID ownerId);

    List<ExperienceImage> findAllByExperienceIdAndCoverTrueAndIdNot(UUID experienceId, UUID id);

    long countByExperienceId(UUID experienceId);

    long countByOwnerId(UUID ownerId);

    boolean existsByFileId(UUID fileId);

    Page<ExperienceImage> findAllByOwnerId(UUID ownerId, Pageable pageable);

    Page<ExperienceImage> findAllByOwnerIdAndExperienceId(UUID ownerId, UUID experienceId, Pageable pageable);

    interface CoverRow {
        UUID getExperienceId();

        UUID getFileId();
    }
}
