package com.lifelab.connect.repository;

import com.lifelab.common.connect.ContentType;
import com.lifelab.connect.entity.ContentLike;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LikeRepository extends JpaRepository<ContentLike, UUID> {

    @Modifying
    @Query(value = "insert into content_likes (id, user_id, target_type, target_id) values (:id, :user, :type, :target) "
            + "on conflict (user_id, target_type, target_id) do nothing", nativeQuery = true)
    int insertIgnore(@Param("id") UUID id, @Param("user") UUID user, @Param("type") String type, @Param("target") UUID target);

    @Modifying
    @Query("delete from ContentLike l where l.userId = :user and l.targetType = :type and l.targetId = :target")
    int remove(@Param("user") UUID user, @Param("type") ContentType type, @Param("target") UUID target);

    long countByTargetTypeAndTargetId(ContentType type, UUID target);

    @Query("select l.targetId as targetId, count(l) as total from ContentLike l where l.targetType = :type and l.targetId in :ids group by l.targetId")
    List<Count> countsFor(@Param("type") ContentType type, @Param("ids") Collection<UUID> ids);

    @Query("select l.targetId from ContentLike l where l.userId = :user and l.targetType = :type and l.targetId in :ids")
    List<UUID> likedAmong(@Param("user") UUID user, @Param("type") ContentType type, @Param("ids") Collection<UUID> ids);

    interface Count {
        UUID getTargetId();

        long getTotal();
    }
}
