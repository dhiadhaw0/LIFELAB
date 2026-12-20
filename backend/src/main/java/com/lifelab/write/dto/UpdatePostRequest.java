package com.lifelab.write.dto;

import com.lifelab.write.model.SaveStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * Full replacement of the editable fields (a missing field clears it). {@code version} is the value from
 * the last response; a stale value is rejected with 409 so concurrent edits never overwrite each other.
 * {@code status} may be omitted to leave it unchanged.
 */
public record UpdatePostRequest(
        @NotNull Long version,
        @Size(max = 200) String title,
        @Size(max = 300) String subtitle,
        @Size(max = 100_000) String content,
        @Size(max = 40) String category,
        @Size(max = 5) List<@Pattern(regexp = TagRules.PATTERN, message = TagRules.MESSAGE) String> tags,
        UUID coverFileId,
        SaveStatus status) {
}
