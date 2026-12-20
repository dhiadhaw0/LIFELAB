package com.lifelab.connect.repository;

import com.lifelab.connect.entity.Follow;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FollowRepository extends JpaRepository<Follow, UUID> {

    /** Race-safe and idempotent: returns 1 when the follow is new, 0 when it already existed. */
    @Modifying
    @Query(value = "insert into follows (id, follower_id, followee_id) values (:id, :follower, :followee) "
            + "on conflict (follower_id, followee_id) do nothing", nativeQuery = true)
    int insertIgnore(@Param("id") UUID id, @Param("follower") UUID follower, @Param("followee") UUID followee);

    @Modifying
    @Query("delete from Follow f where f.followerId = :follower and f.followeeId = :followee")
    int remove(@Param("follower") UUID follower, @Param("followee") UUID followee);

    boolean existsByFollowerIdAndFolloweeId(UUID followerId, UUID followeeId);

    long countByFolloweeId(UUID followeeId);

    long countByFollowerId(UUID followerId);

    Page<Follow> findAllByFolloweeIdOrderByCreatedAtDescIdDesc(UUID followeeId, Pageable pageable);

    Page<Follow> findAllByFollowerIdOrderByCreatedAtDescIdDesc(UUID followerId, Pageable pageable);

    @Query("select f.followeeId from Follow f where f.followerId = :follower")
    List<UUID> followeeIds(@Param("follower") UUID follower);

    @Query("select f.followeeId from Follow f where f.followerId = :follower and f.followeeId in :ids")
    List<UUID> followedAmong(@Param("follower") UUID follower, @Param("ids") Collection<UUID> ids);
}
