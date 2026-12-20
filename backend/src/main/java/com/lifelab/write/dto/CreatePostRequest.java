package com.lifelab.write.dto;

import com.lifelab.write.model.PostKind;
import com.lifelab.write.model.SaveStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Everything is optional except the kind: a new draft may start empty. */
public record CreatePostRequest(
        @NotNull PostKind kind,
        @Size(max = 200) String title,
        @Size(max = 300) String subtitle,
        @Size(max = 100_000) String content,
        @Size(max = 40) String category,
        @Size(max = 5) List<@Pattern(regexp = TagRules.PATTERN, message = TagRules.MESSAGE) String> tags,
        UUID coverFileId,
        SaveStatus status) {
}
