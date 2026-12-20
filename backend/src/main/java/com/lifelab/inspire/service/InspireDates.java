package com.lifelab.inspire.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

/** A challenge day is the person's own calendar day, which can be a day off the server's: the page sends it, within a day. */
@Component
class InspireDates {

    private final Clock clock;

    InspireDates(Clock clock) {
        this.clock = clock;
    }

    LocalDate today(LocalDate requested) {
        LocalDate server = LocalDate.now(clock);
        if (requested == null) {
            return server;
        }
        if (requested.isBefore(server.minusDays(1)) || requested.isAfter(server.plusDays(1))) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "today must be within a day of the server's date");
        }
        return requested;
    }
}
