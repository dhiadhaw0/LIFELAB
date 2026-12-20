package com.lifelab.journey.dto;

import com.lifelab.common.journey.MomentKind;
import java.time.LocalDate;
import java.util.UUID;

/** One entry of the timeline. {@code id} is the id of the article, book, project... it is about. */
public record MomentResponse(
        MomentKind kind,
        MomentKind.Module module,
        UUID id,
        LocalDate date,
        String title,
        String detail,
        Long version) {
}
