package com.lifelab.journey.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.journey.Moment;
import com.lifelab.common.journey.MomentKind;
import com.lifelab.common.journey.MomentSource;
import com.lifelab.common.response.PageResponse;
import com.lifelab.journey.dto.MomentResponse;
import com.lifelab.journey.dto.RecapResponse;
import com.lifelab.journey.dto.RecapResponse.KindCount;
import com.lifelab.journey.dto.RecapResponse.MonthCount;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The timeline of a life: the milestones every module says its owner has reached ({@link MomentSource}), merged and
 * sorted newest first, plus a recap of a month or a year. Nothing is stored here, so the timeline can never disagree with
 * the modules it is made from.
 */
@Service
public class JourneyService {

    static final int MAX_PAGE_SIZE = 50;
    /** The page and size together may not reach further than this many moments; a date range goes further back. */
    static final int MAX_WINDOW = 2000;
    /** A recap reads at most this many moments of each kind for the year. */
    static final int RECAP_LIMIT = 2000;
    private static final int HIGHLIGHTS = 6;
    private static final LocalDate EARLIEST = LocalDate.of(1900, 1, 1);
    private static final LocalDate LATEST = LocalDate.of(2100, 12, 31);

    private static final Comparator<Moment> NEWEST_FIRST = Comparator.comparing(Moment::date).reversed()
            .thenComparing(m -> m.kind().highlightRank())
            .thenComparing(Moment::id, Comparator.reverseOrder());

    private final List<MomentSource> sources;
    private final Clock clock;

    public JourneyService(List<MomentSource> sources, Clock clock) {
        this.sources = sources;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<MomentResponse> timeline(UUID ownerId, MomentKind.Module module, LocalDate from, LocalDate to, int page, int size) {
        LocalDate start = from != null ? from : EARLIEST;
        LocalDate end = to != null ? to : LATEST;
        if (end.isBefore(start)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "to cannot be before from");
        }
        int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int pageNo = Math.max(page, 0);
        int window = (pageNo + 1) * pageSize;
        if (window > MAX_WINDOW) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "Narrow the dates (from and to) to go further back");
        }

        List<MomentSource> chosen = sources.stream().filter(s -> module == null || s.kind().module() == module).toList();
        long total = chosen.stream().mapToLong(s -> s.count(ownerId, start, end)).sum();
        List<Moment> merged = new ArrayList<>();
        for (MomentSource s : chosen) {
            merged.addAll(s.latest(ownerId, start, end, window));
        }
        merged.sort(NEWEST_FIRST);
        List<MomentResponse> items = merged.stream().skip((long) pageNo * pageSize).limit(pageSize).map(JourneyService::response).toList();
        int totalPages = (int) Math.ceil(total / (double) pageSize);
        return new PageResponse<>(items, pageNo, pageSize, total, totalPages, pageNo + 1 >= totalPages);
    }

    @Transactional(readOnly = true)
    public RecapResponse recap(UUID ownerId, Integer year, Integer month) {
        int y = year != null ? year : LocalDate.now(clock).getYear();
        if (y < 1900 || y > 2100) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "year must be between 1900 and 2100");
        }
        if (month != null && (month < 1 || month > 12)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "month must be between 1 and 12");
        }
        LocalDate yearStart = LocalDate.of(y, 1, 1);
        LocalDate yearEnd = LocalDate.of(y, 12, 31);
        LocalDate from = month == null ? yearStart : YearMonth.of(y, month).atDay(1);
        LocalDate to = month == null ? yearEnd : YearMonth.of(y, month).atEndOfMonth();

        List<Moment> all = new ArrayList<>();
        for (MomentSource s : sources) {
            all.addAll(s.latest(ownerId, yearStart, yearEnd, RECAP_LIMIT));
        }
        List<Moment> period = all.stream().filter(m -> !m.date().isBefore(from) && !m.date().isAfter(to)).toList();

        Map<MomentKind, Long> counts = new EnumMap<>(MomentKind.class);
        period.forEach(m -> counts.merge(m.kind(), 1L, Long::sum));
        List<KindCount> byKind = new ArrayList<>();
        for (MomentKind k : MomentKind.values()) {
            byKind.add(new KindCount(k, k.module(), counts.getOrDefault(k, 0L)));
        }

        long[] perMonth = new long[12];
        all.forEach(m -> perMonth[m.date().getMonthValue() - 1]++);
        List<MonthCount> months = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            months.add(new MonthCount(YearMonth.of(y, i + 1).toString(), perMonth[i]));
        }

        List<MomentResponse> highlights = period.stream()
                .sorted(Comparator.<Moment>comparingInt(m -> m.kind().highlightRank()).thenComparing(NEWEST_FIRST))
                .limit(HIGHLIGHTS).sorted(NEWEST_FIRST).map(JourneyService::response).toList();

        int activeDays = (int) period.stream().map(Moment::date).distinct().count();
        return new RecapResponse(y, month, from, to, period.size(), activeDays, byKind, months, highlights);
    }

    private static MomentResponse response(Moment m) {
        return new MomentResponse(m.kind(), m.kind().module(), m.id(), m.date(), m.title(), m.detail(), m.version());
    }
}
