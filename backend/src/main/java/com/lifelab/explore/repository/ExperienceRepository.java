package com.lifelab.explore.repository;

import com.lifelab.explore.entity.Experience;
import com.lifelab.explore.model.ExperienceStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExperienceRepository extends JpaRepository<Experience, UUID>, JpaSpecificationExecutor<Experience> {

    Optional<Experience> findByIdAndOwnerId(UUID id, UUID ownerId);

    @Query("select e.status as status, count(e) as count from Experience e where e.ownerId = :owner group by e.status")
    List<StatusCount> countByStatus(@Param("owner") UUID owner);

    long countByOwnerIdAndFavoriteTrue(UUID ownerId);

    /** The soonest planned experiences first; undated ones last. */
    @Query("select e from Experience e where e.ownerId = :owner and e.status = :status "
            + "order by e.startDate asc nulls last, e.updatedAt desc")
    List<Experience> soonest(@Param("owner") UUID owner, @Param("status") ExperienceStatus status, Pageable page);

    /** The most recent first; undated ones last. */
    @Query("select e from Experience e where e.ownerId = :owner and e.status = :status "
            + "order by e.startDate desc nulls last, e.updatedAt desc")
    List<Experience> latest(@Param("owner") UUID owner, @Param("status") ExperienceStatus status, Pageable page);

    @Query("select e.startDate from Experience e where e.ownerId = :owner and e.status = com.lifelab.explore.model.ExperienceStatus.DONE "
            + "and e.startDate >= :from")
    List<LocalDate> visitedSince(@Param("owner") UUID owner, @Param("from") LocalDate from);

    @Query("select e.category as category, count(e) as count from Experience e where e.ownerId = :owner and e.category is not null "
            + "group by e.category order by count(e) desc, e.category")
    List<CategoryCountRow> categoryCounts(@Param("owner") UUID owner);

    interface StatusCount {
        ExperienceStatus getStatus();

        long getCount();
    }

    interface CategoryCountRow {
        String getCategory();

        long getCount();
    }

    @Query("""
            select e.id as id, e.title as title, e.location as location, coalesce(e.endDate, e.startDate) as day
              from Experience e
             where e.ownerId = :owner and e.status = com.lifelab.explore.model.ExperienceStatus.DONE
               and coalesce(e.endDate, e.startDate) between :from and :to
             order by coalesce(e.endDate, e.startDate) desc, e.id desc
            """)
    List<VisitedRow> visitedBetween(@Param("owner") UUID owner, @Param("from") java.time.LocalDate from,
            @Param("to") java.time.LocalDate to, org.springframework.data.domain.Pageable page);

    @Query("""
            select count(e) from Experience e
             where e.ownerId = :owner and e.status = com.lifelab.explore.model.ExperienceStatus.DONE
               and coalesce(e.endDate, e.startDate) between :from and :to
            """)
    long countVisitedBetween(@Param("owner") UUID owner, @Param("from") java.time.LocalDate from, @Param("to") java.time.LocalDate to);

    interface VisitedRow {
        UUID getId();

        String getTitle();

        String getLocation();

        java.time.LocalDate getDay();
    }

    @Query("""
            select e.id as id, e.ownerId as ownerId, e.title as title, e.location as location, e.description as description,
                   e.updatedAt as updatedAt
              from Experience e where e.id = :id and e.visibility = com.lifelab.explore.model.Visibility.PUBLIC
            """)
    Optional<PublicRow> publicById(@Param("id") UUID id);

    @Query("""
            select e.id as id, e.ownerId as ownerId, e.title as title, e.location as location, e.description as description,
                   e.updatedAt as updatedAt
              from Experience e where e.id in :ids and e.visibility = com.lifelab.explore.model.Visibility.PUBLIC
            """)
    List<PublicRow> publicByIds(@Param("ids") java.util.Collection<UUID> ids);

    @Query("""
            select e.id as id, e.ownerId as ownerId, e.title as title, e.location as location, e.description as description,
                   e.updatedAt as updatedAt
              from Experience e
             where e.ownerId in :owners and e.visibility = com.lifelab.explore.model.Visibility.PUBLIC
             order by e.updatedAt desc, e.id desc
            """)
    List<PublicRow> publicByOwners(@Param("owners") java.util.Collection<UUID> owners, Pageable page);

    @Query("select count(e) from Experience e where e.ownerId in :owners and e.visibility = com.lifelab.explore.model.Visibility.PUBLIC")
    long countPublicByOwners(@Param("owners") java.util.Collection<UUID> owners);

    interface PublicRow {
        UUID getId();

        UUID getOwnerId();

        String getTitle();

        String getLocation();

        String getDescription();

        java.time.Instant getUpdatedAt();
    }

    @Query("""
            select e from Experience e
             where e.ownerId = :owner and (
                   lower(e.title) like :pattern escape '\\' or
                   lower(e.description) like :pattern escape '\\' or
                   lower(e.tips) like :pattern escape '\\' or
                   lower(e.location) like :pattern escape '\\')
             order by e.updatedAt desc, e.id desc
            """)
    List<Experience> searchOwn(@Param("owner") UUID owner, @Param("pattern") String pattern, Pageable pageable);
}
