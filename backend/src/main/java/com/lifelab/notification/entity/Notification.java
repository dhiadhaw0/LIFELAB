package com.lifelab.notification.entity;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.entity.BaseEntity;
import com.lifelab.notification.model.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Something that happened to {@code recipientId}, caused by {@code actorId}, shown in the app until it is read. */
@Entity
@Table(name = "notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification extends BaseEntity {

    @Column(name = "recipient_id", nullable = false, updatable = false)
    private UUID recipientId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 10)
    private NotificationType type;

    @Column(name = "actor_id", nullable = false, updatable = false)
    private UUID actorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", updatable = false, length = 10)
    private ContentType targetType;

    @Column(name = "target_id", updatable = false)
    private UUID targetId;

    /** The title the content had at the time. The recipient owns that content, so keeping it reveals nothing new. */
    @Column(length = 200, updatable = false)
    private String title;

    @Column(length = 200, updatable = false)
    private String excerpt;

    @Setter
    @Column(name = "read_at")
    private Instant readAt;

    public Notification(UUID recipientId, NotificationType type, UUID actorId, ContentType targetType, UUID targetId, String title,
            String excerpt) {
        this.recipientId = recipientId;
        this.type = type;
        this.actorId = actorId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.title = title;
        this.excerpt = excerpt;
    }
}
