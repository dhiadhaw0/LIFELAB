package com.lifelab.notification.repository;

import com.lifelab.notification.entity.Notification;
import com.lifelab.notification.model.NotificationType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Page<Notification> findAllByRecipientIdOrderByCreatedAtDescIdDesc(UUID recipientId, Pageable pageable);

    Page<Notification> findAllByRecipientIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(UUID recipientId, Pageable pageable);

    Optional<Notification> findByIdAndRecipientId(UUID id, UUID recipientId);

    long countByRecipientIdAndReadAtIsNull(UUID recipientId);

    boolean existsByRecipientIdAndTypeAndActorIdAndTargetId(UUID recipientId, NotificationType type, UUID actorId, UUID targetId);

    boolean existsByRecipientIdAndTypeAndActorIdAndTargetIdIsNull(UUID recipientId, NotificationType type, UUID actorId);

    @Modifying
    @Query("update Notification n set n.readAt = :now where n.recipientId = :recipient and n.readAt is null")
    int markAllRead(@Param("recipient") UUID recipient, @Param("now") Instant now);
}
