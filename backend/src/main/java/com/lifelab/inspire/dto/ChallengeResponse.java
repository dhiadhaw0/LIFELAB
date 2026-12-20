package com.lifelab.inspire.dto;

import com.lifelab.inspire.model.ChallengeStatus;
import com.lifelab.inspire.model.IdeaArea;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * {@code todayNumber} is which day of the challenge the caller's today is (1 is the first day; it is 0 or less before the
 * start and above {@code totalDays} after the end). Every day from 1 to {@code totalDays} is listed.
 */
public record ChallengeResponse(
        UUID id,
        String title,
        String description,
        IdeaArea area,
        String catalogKey,
        ChallengeStatus status,
        int totalDays,
        long doneDays,
        LocalDate startDate,
        LocalDate completedOn,
        int todayNumber,
        long version,
        List<Day> days) {

    /** {@code unlocked}: the day has come (done days are always unlocked). {@code prompt}: the catalogue's suggestion, if any. */
    public record Day(int number, LocalDate date, String prompt, boolean done, LocalDate doneOn, String note, boolean unlocked) {
    }
}
