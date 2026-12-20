package com.lifelab.user.repository;

import com.lifelab.user.entity.UserProfile;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {
    Optional<UserProfile> findByUserId(UUID userId);

    /** Profiles of enabled accounts, whatever their visibility: for showing who wrote or did something. */
    @Query("select p from UserProfile p where p.userId in :ids and exists (select 1 from User u where u.id = p.userId and u.enabled = true)")
    List<UserProfile> findEnabledByUserIdIn(@Param("ids") Collection<UUID> ids);

    @Query("select p from UserProfile p where p.userId = :id and p.publicProfile = true "
            + "and exists (select 1 from User u where u.id = p.userId and u.enabled = true)")
    Optional<UserProfile> findPublicByUserId(@Param("id") UUID id);

    @Query("select p.userId from UserProfile p where p.userId in :ids and p.publicProfile = true "
            + "and exists (select 1 from User u where u.id = p.userId and u.enabled = true)")
    List<UUID> findPublicIdsAmong(@Param("ids") Collection<UUID> ids);

    @Query(value = "select p from UserProfile p where p.publicProfile = true and lower(p.displayName) like :pattern escape '\\' "
            + "and exists (select 1 from User u where u.id = p.userId and u.enabled = true) order by lower(p.displayName), p.id",
            countQuery = "select count(p) from UserProfile p where p.publicProfile = true and lower(p.displayName) like :pattern escape '\\' "
                    + "and exists (select 1 from User u where u.id = p.userId and u.enabled = true)")
    Page<UserProfile> searchPublic(@Param("pattern") String pattern, Pageable pageable);
}
