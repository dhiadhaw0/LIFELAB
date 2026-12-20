package com.lifelab.grow.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.grow.dto.MoodRequest;
import com.lifelab.grow.dto.MoodResponse;
import com.lifelab.grow.entity.MoodEntry;
import com.lifelab.grow.mapper.GrowMapper;
import com.lifelab.grow.repository.MoodRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The daily mood check-in: one per day, mood and energy from 1 to 5 and a private note. It is a tool for personal
 * reflection about how days feel, not a medical or diagnostic instrument, and nothing is ever inferred from it.
 */
@Service
public class MoodService {

    static final int MAX_RANGE_DAYS = 366;

    private final MoodRepository moods;
    private final GrowDates dates;
    private final GrowMapper mapper;

    public MoodService(MoodRepository moods, GrowDates dates, GrowMapper mapper) {
        this.moods = moods;
        this.dates = dates;
        this.mapper = mapper;
    }

    /** The check-ins from {@code from} to {@code to}, oldest first. Defaults: the 30 days up to the caller's today. */
    @Transactional(readOnly = true)
    public List<MoodResponse> range(UUID ownerId, LocalDate from, LocalDate to, LocalDate requestedToday) {
        LocalDate end = to != null ? to : dates.today(requestedToday);
        LocalDate start = from != null ? from : end.minusDays(29);
        if (start.isAfter(end)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "from must not be after to");
        }
        if (ChronoUnit.DAYS.between(start, end) >= MAX_RANGE_DAYS) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "Ask for at most " + MAX_RANGE_DAYS + " days at a time");
        }
        return moods.findAllByOwnerIdAndEntryDateBetweenOrderByEntryDate(ownerId, start, end).stream().map(mapper::toResponse).toList();
    }

    /** Creates the day's check-in or replaces it; saving the same day twice never makes two. */
    @Transactional
    public MoodResponse save(UUID ownerId, LocalDate date, MoodRequest r) {
        dates.requireNotInFuture(date, "A check-in");
        MoodEntry e = moods.findByOwnerIdAndEntryDate(ownerId, date)
                .orElseGet(() -> new MoodEntry(ownerId, date, r.mood().shortValue()));
        e.setMood(r.mood().shortValue());
        e.setEnergy(r.energy() == null ? null : r.energy().shortValue());
        String note = r.note() == null ? "" : r.note().replace("\u0000", "").strip();
        e.setNote(note.isEmpty() ? null : note);
        moods.saveAndFlush(e);
        return mapper.toResponse(e);
    }

    @Transactional
    public void delete(UUID ownerId, LocalDate date) {
        moods.delete(moods.findByOwnerIdAndEntryDate(ownerId, date).orElseThrow(() -> ResourceNotFoundException.of("Check-in")));
    }
}
