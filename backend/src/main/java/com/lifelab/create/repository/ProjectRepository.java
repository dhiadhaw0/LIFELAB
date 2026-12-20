package com.lifelab.create.repository;

import org.springframework.data.domain.Pageable;
import com.lifelab.create.entity.Project;
import com.lifelab.create.model.ProjectStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectRepository extends JpaRepository<Project, UUID>, JpaSpecificationExecutor<Project> {

    Optional<Project> findByIdAndOwnerId(UUID id, UUID ownerId);

    boolean existsByCoverFileIdAndIdNot(UUID coverFileId, UUID id);

    List<Project> findTop5ByOwnerIdAndStatusOrderByUpdatedAtDesc(UUID ownerId, ProjectStatus status);

    @Query("select p.status as status, count(p) as count from Project p where p.ownerId = :owner group by p.status")
    List<StatusCount> countByStatus(@Param("owner") UUID owner);

    @Query("select p.completedOn from Project p where p.ownerId = :owner and p.status = com.lifelab.create.model.ProjectStatus.COMPLETED and p.completedOn >= :from")
    List<LocalDate> completedSince(@Param("owner") UUID owner, @Param("from") LocalDate from);

    @Query("select p.category as category, count(p) as count from Project p where p.ownerId = :owner and p.category is not null group by p.category order by count(p) desc, p.category")
    List<CategoryCountRow> categoryCounts(@Param("owner") UUID owner);

    interface StatusCount {
        ProjectStatus getStatus();

        long getCount();
    }

    interface CategoryCountRow {
        String getCategory();

        long getCount();
    }

    @Query("""
            select p.id as id, p.title as title, p.category as category, p.completedOn as completedOn
              from Project p
             where p.ownerId = :owner and p.status = com.lifelab.create.model.ProjectStatus.COMPLETED
               and p.completedOn between :from and :to
             order by p.completedOn desc, p.id desc
            """)
    List<CompletedRow> completedBetween(@Param("owner") UUID owner, @Param("from") java.time.LocalDate from,
            @Param("to") java.time.LocalDate to, org.springframework.data.domain.Pageable page);

    @Query("""
            select count(p) from Project p
             where p.ownerId = :owner and p.status = com.lifelab.create.model.ProjectStatus.COMPLETED
               and p.completedOn between :from and :to
            """)
    long countCompletedBetween(@Param("owner") UUID owner, @Param("from") java.time.LocalDate from, @Param("to") java.time.LocalDate to);

    interface CompletedRow {
        UUID getId();

        String getTitle();

        String getCategory();

        java.time.LocalDate getCompletedOn();
    }

    @Query("""
            select p from Project p
             where p.ownerId = :owner and (
                   lower(p.title) like :pattern escape '\\' or
                   lower(p.description) like :pattern escape '\\' or
                   lower(p.notes) like :pattern escape '\\' or
                   lower(p.finalResult) like :pattern escape '\\')
             order by p.updatedAt desc, p.id desc
            """)
    List<Project> searchOwn(@Param("owner") UUID owner, @Param("pattern") String pattern, Pageable pageable);
}
