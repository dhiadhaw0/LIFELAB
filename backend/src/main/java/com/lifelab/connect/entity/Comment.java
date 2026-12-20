package com.lifelab.connect.entity;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A plain-text comment on public content. Never edited; its author or the content's owner can remove it. */
@Entity
@Table(name = "comments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comment extends BaseEntity {

    @Column(name = "author_id", nullable = false, updatable = false)
    private UUID authorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, updatable = false, length = 10)
    private ContentType targetType;

    @Column(name = "target_id", nullable = false, updatable = false)
    private UUID targetId;

    @Column(nullable = false, updatable = false, length = 1000)
    private String body;

    public Comment(UUID authorId, ContentType targetType, UUID targetId, String body) {
        this.authorId = authorId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.body = body;
    }
}
