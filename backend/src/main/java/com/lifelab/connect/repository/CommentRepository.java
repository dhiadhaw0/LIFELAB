package com.lifelab.connect.repository;

import com.lifelab.common.connect.ContentType;
import com.lifelab.connect.entity.Comment;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CommentRepository extends JpaRepository<Comment, UUID> {

    Page<Comment> findAllByTargetTypeAndTargetIdOrderByCreatedAtAscIdAsc(ContentType type, UUID target, Pageable pageable);

    long countByTargetTypeAndTargetId(ContentType type, UUID target);

    @Query("select c.targetId as targetId, count(c) as total from Comment c where c.targetType = :type and c.targetId in :ids group by c.targetId")
    List<CommentCount> countsFor(@Param("type") ContentType type, @Param("ids") Collection<UUID> ids);

    interface CommentCount {
        UUID getTargetId();

        long getTotal();
    }
}
