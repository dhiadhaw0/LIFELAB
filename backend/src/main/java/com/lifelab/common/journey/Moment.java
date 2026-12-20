package com.lifelab.common.journey;

import java.time.LocalDate;
import java.util.UUID;

/**
 * One entry of the life timeline. {@code id} is the id of the thing it is about (the article, the book...), so the page
 * can link to it. {@code version} is only set for the user's own life moments, which can be edited in place.
 */
public record Moment(MomentKind kind, UUID id, LocalDate date, String title, String detail, Long version) {

    public Moment(MomentKind kind, UUID id, LocalDate date, String title, String detail) {
        this(kind, id, date, title, detail, null);
    }
}
