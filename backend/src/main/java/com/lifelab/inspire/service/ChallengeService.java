package com.lifelab.inspire.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.inspire.dto.CatalogEntryResponse;
import com.lifelab.inspire.dto.ChallengeRequest;
import com.lifelab.inspire.dto.ChallengeResponse;
import com.lifelab.inspire.dto.ChallengeSummary;
import com.lifelab.inspire.dto.DayRequest;
import com.lifelab.inspire.entity.Challenge;
import com.lifelab.inspire.entity.ChallengeDay;
import com.lifelab.inspire.model.ChallengeStatus;
import com.lifelab.inspire.repository.ChallengeDayRepository;
import com.lifelab.inspire.repository.ChallengeRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creative challenges: a few days of doing one small thing, one day at a time. Catching up on a missed day is always
 * allowed (a day is never "lost"), a day that has not come yet cannot be ticked, and a challenge is never "failed": it
 * can be let go and picked up again. Private to its owner.
 */
@Service
public class ChallengeService {

    static final int MAX_ACTIVE = 5;
    static final int MAX_CHALLENGES = 200;
    static final int MAX_START_DISTANCE_DAYS = 30;
    private static final int MAX_PAGE_SIZE = 50;

    private final ChallengeRepository challenges;
    private final ChallengeDayRepository days;
    private final ChallengeCatalog catalog;
    private final InspireDates dates;

    public ChallengeService(ChallengeRepository challenges, ChallengeDayRepository days, ChallengeCatalog catalog, InspireDates dates) {
        this.challenges = challenges;
        this.days = days;
        this.catalog = catalog;
        this.dates = dates;
    }

    public List<CatalogEntryResponse> catalog() {
        return catalog.all().stream().map(e -> new CatalogEntryResponse(e.key(), e.title(), e.description(), e.area(), e.totalDays(), e.prompts())).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ChallengeSummary> list(UUID ownerId, ChallengeStatus status, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.desc("id")));
        var found = status == null ? challenges.findByOwnerId(ownerId, pageable) : challenges.findByOwnerIdAndStatus(ownerId, status, pageable);
        Map<UUID, Long> done = days.doneCounts(found.getContent().stream().map(Challenge::getId).toList()).stream()
                .collect(Collectors.toMap(ChallengeDayRepository.DoneCount::getChallengeId, ChallengeDayRepository.DoneCount::getDone));
        return PageResponse.from(found, c -> summary(c, done.getOrDefault(c.getId(), 0L)));
    }

    @Transactional(readOnly = true)
    public ChallengeResponse get(UUID ownerId, UUID id, LocalDate requestedToday) {
        return respond(owned(ownerId, id), dates.today(requestedToday));
    }

    @Transactional
    public ChallengeResponse start(UUID ownerId, ChallengeRequest r) {
        LocalDate today = dates.today(r.today());
        var entry = r.catalogKey() == null ? null : catalog.find(r.catalogKey())
                .orElseThrow(() -> new BadRequestException(ErrorCode.VALIDATION_FAILED, "Unknown catalogue challenge"));
        String title = clean(r.title()).strip();
        if (entry != null && title.isEmpty()) {
            title = entry.title();
        }
        if (title.isEmpty()) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "title is required");
        }
        int totalDays;
        if (entry != null) {
            totalDays = entry.totalDays();
        } else if (r.totalDays() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "totalDays is required");
        } else {
            totalDays = r.totalDays();
        }
        String description = blankToNull(r.description());
        if (description == null && entry != null) {
            description = entry.description();
        }
        LocalDate start = r.startDate() == null ? today : r.startDate();
        if (Math.abs(ChronoUnit.DAYS.between(today, start)) > MAX_START_DISTANCE_DAYS) {
            throw new BusinessRuleException("A challenge can start up to " + MAX_START_DISTANCE_DAYS + " days before or after today");
        }
        if (challenges.countByOwnerId(ownerId) >= MAX_CHALLENGES) {
            throw new BusinessRuleException("You can keep at most " + MAX_CHALLENGES + " challenges. Delete some old ones first");
        }
        requireRoomToStart(ownerId);
        Challenge c = new Challenge(ownerId, title, description, r.area() != null ? r.area() : entry == null ? null : entry.area(),
                entry == null ? null : entry.key(), totalDays, start);
        challenges.saveAndFlush(c);
        return respond(c, today);
    }

    /** Ticks a day as done (again is fine: it only replaces the note). Finishing the last one completes the challenge. */
    @Transactional
    public ChallengeResponse markDay(UUID ownerId, UUID id, int number, DayRequest r) {
        Challenge c = owned(ownerId, id);
        LocalDate today = dates.today(r.today());
        requireDay(c, number);
        if (c.getStatus() == ChallengeStatus.LET_GO) {
            throw new BusinessRuleException("Pick this challenge up again before ticking a day");
        }
        if (c.getStartDate().plusDays(number - 1L).isAfter(today)) {
            throw new BusinessRuleException("Day " + number + " has not come yet");
        }
        String note = blankToNull(r.note());
        var existing = days.findByChallengeIdAndDayNumber(id, (short) number);
        if (existing.isPresent()) {
            existing.get().setNote(note);
            days.saveAndFlush(existing.get());
        } else {
            days.saveAndFlush(new ChallengeDay(id, ownerId, number, today, note));
        }
        if (c.getStatus() == ChallengeStatus.ACTIVE && days.countByChallengeId(id) >= c.getTotalDays()) {
            c.setStatus(ChallengeStatus.COMPLETED);
            c.setCompletedOn(today);
        }
        challenges.saveAndFlush(c);
        return respond(c, today);
    }

    /** Takes a tick back. A completed challenge becomes active again. */
    @Transactional
    public ChallengeResponse unmarkDay(UUID ownerId, UUID id, int number, java.time.LocalDate requestedToday) {
        Challenge c = owned(ownerId, id);
        LocalDate today = dates.today(requestedToday);
        requireDay(c, number);
        days.findByChallengeIdAndDayNumber(id, (short) number).ifPresent(days::delete);
        days.flush();
        if (c.getStatus() == ChallengeStatus.COMPLETED) {
            requireRoomToStart(ownerId);
            c.setStatus(ChallengeStatus.ACTIVE);
            c.setCompletedOn(null);
        }
        challenges.saveAndFlush(c);
        return respond(c, today);
    }

    /** Let a challenge go, or pick it up again (which completes it at once if every day was already done). */
    @Transactional
    public ChallengeResponse setStatus(UUID ownerId, UUID id, ChallengeStatus target, LocalDate requestedToday) {
        Challenge c = owned(ownerId, id);
        LocalDate today = dates.today(requestedToday);
        if (target == ChallengeStatus.COMPLETED) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "A challenge is completed by doing every day, not by choosing it");
        }
        if (target == ChallengeStatus.LET_GO && c.getStatus() == ChallengeStatus.ACTIVE) {
            c.setStatus(ChallengeStatus.LET_GO);
        } else if (target == ChallengeStatus.ACTIVE && c.getStatus() == ChallengeStatus.LET_GO) {
            requireRoomToStart(ownerId);
            if (days.countByChallengeId(id) >= c.getTotalDays()) {
                c.setStatus(ChallengeStatus.COMPLETED);
                c.setCompletedOn(today);
            } else {
                c.setStatus(ChallengeStatus.ACTIVE);
            }
        }
        challenges.saveAndFlush(c);
        return respond(c, today);
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        challenges.delete(owned(ownerId, id));
    }

    // ---------- helpers ----------

    private void requireRoomToStart(UUID ownerId) {
        if (challenges.countByOwnerIdAndStatus(ownerId, ChallengeStatus.ACTIVE) >= MAX_ACTIVE) {
            throw new BusinessRuleException("You already have " + MAX_ACTIVE + " challenges going. Finish or let one go first");
        }
    }

    private static void requireDay(Challenge c, int number) {
        if (number < 1 || number > c.getTotalDays()) {
            throw ResourceNotFoundException.of("Day");
        }
    }

    private Challenge owned(UUID ownerId, UUID id) {
        return challenges.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Challenge"));
    }

    private static ChallengeSummary summary(Challenge c, long done) {
        return new ChallengeSummary(c.getId(), c.getTitle(), c.getArea(), c.getStatus(), c.getTotalDays(), done, c.getStartDate(), c.getCompletedOn());
    }

    private ChallengeResponse respond(Challenge c, LocalDate today) {
        Map<Integer, ChallengeDay> done = days.findByChallengeIdOrderByDayNumber(c.getId()).stream()
                .collect(Collectors.toMap(d -> (int) d.getDayNumber(), Function.identity(), (a, b) -> a, HashMap::new));
        List<String> prompts = c.getCatalogKey() == null ? List.of() : catalog.find(c.getCatalogKey()).map(ChallengeCatalog.Entry::prompts).orElse(List.of());
        List<ChallengeResponse.Day> view = new ArrayList<>();
        for (int n = 1; n <= c.getTotalDays(); n++) {
            LocalDate date = c.getStartDate().plusDays(n - 1L);
            ChallengeDay d = done.get(n);
            view.add(new ChallengeResponse.Day(n, date, n <= prompts.size() ? prompts.get(n - 1) : null, d != null, d == null ? null : d.getDoneOn(),
                    d == null ? null : d.getNote(), d != null || !date.isAfter(today)));
        }
        int todayNumber = (int) ChronoUnit.DAYS.between(c.getStartDate(), today) + 1;
        return new ChallengeResponse(c.getId(), c.getTitle(), c.getDescription(), c.getArea(), c.getCatalogKey(), c.getStatus(), c.getTotalDays(),
                done.size(), c.getStartDate(), c.getCompletedOn(), todayNumber, c.getVersion(), view);
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }

    private static String blankToNull(String s) {
        String c = clean(s).strip();
        return c.isEmpty() ? null : c;
    }
}
