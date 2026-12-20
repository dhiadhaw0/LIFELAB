package com.lifelab.notification.service;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.notification.dto.NotificationResponse;
import com.lifelab.notification.entity.Notification;
import com.lifelab.notification.model.NotificationType;
import com.lifelab.notification.repository.NotificationRepository;
import com.lifelab.user.dto.Identity;
import com.lifelab.user.service.PublicProfileService;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * In-app notifications. They are created by the actions that cause them (a follow, a like, a comment), in the same
 * transaction, and are only ever readable by their recipient.
 */
@Service
public class NotificationService {

    private static final int MAX_PAGE_SIZE = 50;

    private final NotificationRepository notifications;
    private final PublicProfileService profiles;
    private final Clock clock;

    public NotificationService(NotificationRepository notifications, PublicProfileService profiles, Clock clock) {
        this.notifications = notifications;
        this.profiles = profiles;
        this.clock = clock;
    }

    /**
     * Tells {@code recipientId} that {@code actorId} did something. Nobody is notified of their own actions, and a
     * follow or a like is announced once per person and target, however often it is repeated.
     */
    @Transactional
    public void notify(UUID recipientId, UUID actorId, NotificationType type, ContentType targetType, UUID targetId, String title,
            String excerpt) {
        if (recipientId.equals(actorId)) {
            return;
        }
        if (type != NotificationType.COMMENTED) {
            boolean already = targetId == null
                    ? notifications.existsByRecipientIdAndTypeAndActorIdAndTargetIdIsNull(recipientId, type, actorId)
                    : notifications.existsByRecipientIdAndTypeAndActorIdAndTargetId(recipientId, type, actorId, targetId);
            if (already) {
                return;
            }
        }
        notifications.save(new Notification(recipientId, type, actorId, targetType, targetId, cut(title, 200), cut(excerpt, 200)));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(UUID recipientId, boolean unreadOnly, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
        Page<Notification> found = unreadOnly
                ? notifications.findAllByRecipientIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(recipientId, pageable)
                : notifications.findAllByRecipientIdOrderByCreatedAtDescIdDesc(recipientId, pageable);
        Set<UUID> actors = found.getContent().stream().map(Notification::getActorId).collect(Collectors.toSet());
        Map<UUID, Identity> who = profiles.identities(actors);
        return PageResponse.from(found, n -> new NotificationResponse(n.getId(), n.getType(), who.get(n.getActorId()), n.getTargetType(),
                n.getTargetId(), n.getTitle(), n.getExcerpt(), n.getReadAt() != null, n.getCreatedAt()));
    }

    @Transactional(readOnly = true)
    public long unreadCount(UUID recipientId) {
        return notifications.countByRecipientIdAndReadAtIsNull(recipientId);
    }

    @Transactional
    public void markRead(UUID recipientId, UUID id) {
        Notification n = notifications.findByIdAndRecipientId(id, recipientId).orElseThrow(() -> ResourceNotFoundException.of("Notification"));
        if (n.getReadAt() == null) {
            n.setReadAt(Instant.now(clock));
        }
    }

    @Transactional
    public int markAllRead(UUID recipientId) {
        return notifications.markAllRead(recipientId, Instant.now(clock));
    }

    private static String cut(String s, int max) {
        return s == null ? null : s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
