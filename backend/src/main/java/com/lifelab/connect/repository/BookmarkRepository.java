package com.lifelab.connect.repository;

import com.lifelab.common.connect.ContentType;
import com.lifelab.connect.entity.Bookmark;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookmarkRepository extends JpaRepository<Bookmark, UUID> {

    @Modifying
    @Query(value = "insert into bookmarks (id, user_id, target_type, target_id) values (:id, :user, :type, :target) "
            + "on conflict (user_id, target_type, target_id) do nothing", nativeQuery = true)
    int insertIgnore(@Param("id") UUID id, @Param("user") UUID user, @Param("type") String type, @Param("target") UUID target);

    @Modifying
    @Query("delete from Bookmark b where b.userId = :user and b.targetType = :type and b.targetId = :target")
    int remove(@Param("user") UUID user, @Param("type") ContentType type, @Param("target") UUID target);

    long countByUserId(UUID userId);

    Page<Bookmark> findAllByUserIdOrderByCreatedAtDescIdDesc(UUID userId, Pageable pageable);

    @Query("select b.targetId from Bookmark b where b.userId = :user and b.targetType = :type and b.targetId in :ids")
    List<UUID> bookmarkedAmong(@Param("user") UUID user, @Param("type") ContentType type, @Param("ids") Collection<UUID> ids);
}
