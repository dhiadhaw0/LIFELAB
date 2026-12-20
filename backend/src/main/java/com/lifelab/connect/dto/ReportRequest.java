package com.lifelab.connect.dto;

import com.lifelab.connect.model.ReportReason;
import com.lifelab.connect.model.ReportTarget;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ReportRequest(
        @NotNull ReportTarget targetType,
        @NotNull UUID targetId,
        @NotNull ReportReason reason,
        @Size(max = 500) String details) {
}
