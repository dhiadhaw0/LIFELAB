package com.lifelab.connect.dto;

import com.lifelab.common.connect.ContentType;
import com.lifelab.user.dto.Identity;
import java.time.Instant;
import java.util.UUID;

/** A public article or experience as shown in a feed or on a profile. {@code author} is absent if the account is gone. */
public record ContentCard(
        ContentType type,
        UUID id,
        String title,
        String summary,
        String coverUrl,
        Instant at,
        Identity author,
        Engagement engagement) {
}
