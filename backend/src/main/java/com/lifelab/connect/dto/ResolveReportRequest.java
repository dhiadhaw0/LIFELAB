package com.lifelab.connect.dto;

import com.lifelab.connect.model.ReportStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** {@code status} is RESOLVED (acted on) or DISMISSED. {@code removeComment} deletes the reported comment. */
public record ResolveReportRequest(@NotNull ReportStatus status, @Size(max = 500) String note, Boolean removeComment) {
}
