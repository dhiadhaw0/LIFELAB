package com.lifelab.common.journey;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Implemented by a module to say which of its items are milestones in its owner's life. The journey module collects every
 * implementation and merges them, so the timeline is always computed from the modules' own data: nothing is copied,
 * nothing can go stale, and a module never has to know about the timeline.
 *
 * <p>Implementations only ever look at {@code ownerId}'s own items (the timeline is private to its owner) and live in
 * their own module, next to the repositories they read.
 */
public interface MomentSource {

    MomentKind kind();

    /** The newest moments of {@code ownerId} dated within {@code [from, to]}, newest first, at most {@code limit}. */
    List<Moment> latest(UUID ownerId, LocalDate from, LocalDate to, int limit);

    long count(UUID ownerId, LocalDate from, LocalDate to);
}
