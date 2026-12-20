package com.lifelab.grow.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ErrorCode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import org.springframework.stereotype.Component;

/**
 * Habits, check-ins and the week view are about the user's own calendar day, which can be a day ahead of or behind the
 * server's. The page therefore sends its local date; the server accepts it within a day of its own and otherwise
 * refuses it, so a wrong clock cannot write far into the future.
 */
@Component
class GrowDates {

    private final Clock clock;

    GrowDates(Clock clock) {
        this.clock = clock;
    }

    LocalDate serverToday() {
        return LocalDate.now(clock);
    }

    /** The caller's "today": the requested date when it is plausible, the server's otherwise absent. */
    LocalDate today(LocalDate requested) {
        LocalDate server = serverToday();
        if (requested == null) {
            return server;
        }
        if (requested.isBefore(server.minusDays(1)) || requested.isAfter(server.plusDays(1))) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "today must be within a day of the server's date");
        }
        return requested;
    }

    /** A date a person may write something under: any day up to the end of tomorrow somewhere on Earth. */
    void requireNotInFuture(LocalDate date, String what) {
        if (date.isAfter(serverToday().plusDays(1))) {
            throw new BusinessRuleException(what + " cannot be dated in the future");
        }
    }

    static LocalDate monday(LocalDate d) {
        return d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
