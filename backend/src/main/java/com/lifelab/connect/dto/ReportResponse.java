package com.lifelab.connect.dto;

import com.lifelab.connect.model.ReportReason;
import com.lifelab.connect.model.ReportStatus;
import com.lifelab.connect.model.ReportTarget;
import com.lifelab.user.dto.Identity;
import java.time.Instant;
import java.util.UUID;

/** {@code preview} is what the report is about, as it is now (a title, a comment's text, a name), absent once gone. */
public record ReportResponse(
        UUID id,
        ReportTarget targetType,
        UUID targetId,
        String preview,
        ReportReason reason,
        String details,
        ReportStatus status,
        Identity reporter,
        Instant createdAt,
        Instant resolvedAt,
        String note) {
}
