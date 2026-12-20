package com.lifelab.notification.dto;

import com.lifelab.common.connect.ContentType;
import com.lifelab.notification.model.NotificationType;
import com.lifelab.user.dto.Identity;
import java.time.Instant;
import java.util.UUID;

/** {@code actor} is absent when that person's account is gone or disabled. */
public record NotificationResponse(
        UUID id,
        NotificationType type,
        Identity actor,
        ContentType targetType,
        UUID targetId,
        String title,
        String excerpt,
        boolean read,
        Instant createdAt) {
}
