package com.lifelab.inspire.dto;

import com.lifelab.inspire.model.IdeaArea;
import com.lifelab.inspire.model.IdeaStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Used for create and update (a full replacement: an absent note or area is cleared). {@code version} is required on
 * update. An absent {@code status} or {@code pinned} means the default on create (new, not pinned) and "unchanged" on update.
 */
public record IdeaRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 5000) String note,
        IdeaArea area,
        IdeaStatus status,
        Boolean pinned,
        Long version) {
}
