package com.lifelab.journey.dto;

import com.lifelab.common.journey.MomentKind;
import java.time.LocalDate;
import java.util.List;

/**
 * A look back at a month ({@code month} set) or a whole year. {@code months} always covers the whole year, so a monthly
 * recap can still show where it sits in the year; {@code total}, {@code byKind}, {@code activeDays} and
 * {@code highlights} are about the chosen period only.
 */
public record RecapResponse(
        int year,
        Integer month,
        LocalDate from,
        LocalDate to,
        long total,
        int activeDays,
        List<KindCount> byKind,
        List<MonthCount> months,
        List<MomentResponse> highlights) {

    public record KindCount(MomentKind kind, MomentKind.Module module, long count) {
    }

    /** {@code month} is "2026-03". */
    public record MonthCount(String month, long count) {
    }
}
