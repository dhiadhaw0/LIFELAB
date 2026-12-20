package com.lifelab.read.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.read.dto.BookFilter;
import com.lifelab.read.dto.BookRequest;
import com.lifelab.read.dto.BookResponse;
import com.lifelab.read.dto.BookSummary;
import com.lifelab.read.dto.CategoryCount;
import com.lifelab.read.dto.MonthCount;
import com.lifelab.read.dto.ReadingStats;
import com.lifelab.read.entity.Book;
import com.lifelab.read.entity.ReadingProgress;
import com.lifelab.read.mapper.ReadMapper;
import com.lifelab.read.model.BookSortField;
import com.lifelab.read.model.BookStatus;
import com.lifelab.read.model.NoteType;
import com.lifelab.read.repository.BookRepository;
import com.lifelab.read.repository.BookSpecifications;
import com.lifelab.read.repository.ReadingNoteRepository;
import com.lifelab.read.repository.ReadingProgressRepository;
import com.lifelab.read.repository.SavedLinkRepository;
import com.lifelab.storage.model.FilePurpose;
import com.lifelab.storage.service.FileService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The reading library. Every operation is scoped to the owner; another user's book is always "not found".
 * The rules that keep a book's status, pages and dates consistent live here (and are backed by CHECK constraints).
 */
@Service
public class BookService {

    private static final int MAX_PAGE_SIZE = 50;

    private final BookRepository books;
    private final ReadingProgressRepository progress;
    private final ReadingNoteRepository notes;
    private final SavedLinkRepository links;
    private final FileService files;
    private final ReadMapper mapper;
    private final Clock clock;

    public BookService(BookRepository books, ReadingProgressRepository progress, ReadingNoteRepository notes,
            SavedLinkRepository links, FileService files, ReadMapper mapper, Clock clock) {
        this.books = books;
        this.progress = progress;
        this.notes = notes;
        this.links = links;
        this.files = files;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<BookSummary> list(UUID ownerId, BookFilter filter, String sort, boolean ascending, int page, int size) {
        BookSortField field = BookSortField.parse(sort);
        Sort.Order order = new Sort.Order(ascending ? Sort.Direction.ASC : Sort.Direction.DESC, field.property());
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(order, new Sort.Order(Sort.Direction.DESC, "id")));
        var spec = BookSpecifications.of(ownerId, filter.status(), filter.category(), filter.query(), filter.minRating());
        return PageResponse.from(books.findAll(spec, pageable), mapper::toSummary);
    }

    @Transactional(readOnly = true)
    public BookResponse get(UUID ownerId, UUID id) {
        return mapper.toResponse(owned(ownerId, id));
    }

    @Transactional
    public BookResponse create(UUID ownerId, BookRequest r) {
        Book book = new Book(ownerId, r.title().strip());
        int before = book.getCurrentPage();
        apply(book, r, true);
        book.setCoverFileId(checkCover(ownerId, book, r.coverFileId()));
        books.saveAndFlush(book);
        logProgress(book, before);
        return mapper.toResponse(book);
    }

    @Transactional
    public BookResponse update(UUID ownerId, UUID id, BookRequest r) {
        if (r.version() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "version is required");
        }
        Book book = owned(ownerId, id);
        if (book.getVersion() != r.version()) {
            throw new ConflictException("This was changed somewhere else. Reload to see the latest version.");
        }
        int before = book.getCurrentPage();
        apply(book, r, false);

        UUID oldCover = book.getCoverFileId();
        UUID newCover = checkCover(ownerId, book, r.coverFileId());
        book.setCoverFileId(newCover);
        books.saveAndFlush(book);
        logProgress(book, before);

        if (oldCover != null && !Objects.equals(oldCover, newCover)) {
            files.delete(ownerId, oldCover); // a cover belongs to exactly one book
        }
        return mapper.toResponse(book);
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        Book book = owned(ownerId, id);
        UUID cover = book.getCoverFileId();
        books.delete(book); // notes, progress history and list entries go with it (ON DELETE CASCADE)
        books.flush();
        if (cover != null) {
            files.delete(ownerId, cover);
        }
    }

    /**
     * Records where the reader is now. The status follows the page: leaving page 0 starts the book, reaching the last
     * page finishes it, and going back from the end reopens it.
     */
    @Transactional
    public BookResponse updateProgress(UUID ownerId, UUID id, int page) {
        Book book = owned(ownerId, id);
        Integer total = book.getTotalPages();
        if (total != null && page > total) {
            throw new BusinessRuleException("That page is beyond the last page (" + total + ")");
        }
        int before = book.getCurrentPage();
        if (page == before) {
            return mapper.toResponse(book);
        }
        LocalDate today = LocalDate.now(clock);
        book.setCurrentPage(page);
        if (page == 0) {
            book.setStatus(BookStatus.PLANNED);
            book.setStartedOn(null);
            book.setFinishedOn(null);
        } else if (total != null && page == total) {
            book.setStatus(BookStatus.COMPLETED);
            if (book.getStartedOn() == null) {
                book.setStartedOn(today);
            }
            if (book.getFinishedOn() == null) {
                book.setFinishedOn(today);
            }
        } else {
            if (book.getStatus() == BookStatus.PLANNED) {
                book.setStatus(BookStatus.READING);
                if (book.getStartedOn() == null) {
                    book.setStartedOn(today);
                }
            } else if (book.getStatus() == BookStatus.COMPLETED && total != null) {
                book.setStatus(BookStatus.READING); // went back from the last page
                book.setFinishedOn(null);
            }
        }
        books.saveAndFlush(book);
        logProgress(book, before);
        return mapper.toResponse(book);
    }

    @Transactional(readOnly = true)
    public List<CategoryCount> categories(UUID ownerId) {
        return books.categoryCounts(ownerId).stream().map(c -> new CategoryCount(c.getCategory(), c.getCount())).toList();
    }

    @Transactional(readOnly = true)
    public ReadingStats stats(UUID ownerId) {
        Map<BookStatus, Long> byStatus = new EnumMap<>(BookStatus.class);
        books.countByStatus(ownerId).forEach(r -> byStatus.put(r.getStatus(), r.getCount()));
        long planned = byStatus.getOrDefault(BookStatus.PLANNED, 0L);
        long reading = byStatus.getOrDefault(BookStatus.READING, 0L);
        long completed = byStatus.getOrDefault(BookStatus.COMPLETED, 0L);

        Instant now = Instant.now(clock);
        long pages30 = Math.max(0, progress.pagesSince(ownerId, now.minus(Duration.ofDays(30))));

        LocalDate today = LocalDate.now(clock);
        YearMonth thisMonth = YearMonth.from(today);
        YearMonth from = thisMonth.minusMonths(11);
        Map<YearMonth, Long> perMonth = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            perMonth.put(from.plusMonths(i), 0L);
        }
        long completedThisYear = 0;
        LocalDate yearStart = today.withDayOfYear(1);
        LocalDate since = yearStart.isBefore(from.atDay(1)) ? yearStart : from.atDay(1); // covers both the chart and the year total
        for (LocalDate d : books.finishedSince(ownerId, since)) {
            if (d.getYear() == today.getYear()) {
                completedThisYear++;
            }
            perMonth.computeIfPresent(YearMonth.from(d), (k, v) -> v + 1);
        }

        Double avg = books.averageRating(ownerId);
        List<BookSummary> now5 = books.findTop5ByOwnerIdAndStatusOrderByUpdatedAtDesc(ownerId, BookStatus.READING)
                .stream().map(mapper::toSummary).toList();
        List<MonthCount> months = new ArrayList<>();
        perMonth.forEach((m, c) -> months.add(new MonthCount(m.toString(), c)));

        return new ReadingStats(planned + reading + completed, planned, reading, completed,
                books.totalPagesRead(ownerId), pages30, completedThisYear,
                avg == null ? null : Math.round(avg * 10) / 10.0,
                notes.countByOwnerIdAndType(ownerId, NoteType.NOTE), notes.countByOwnerIdAndType(ownerId, NoteType.QUOTE),
                links.countByOwnerIdAndReadFalse(ownerId), now5, months, categories(ownerId));
    }

    // ---- helpers ----

    private Book owned(UUID ownerId, UUID id) {
        return books.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Book"));
    }

    /** Applies the editable fields and keeps status, pages and dates consistent with each other. */
    private void apply(Book book, BookRequest r, boolean creating) {
        book.setTitle(clean(r.title()).strip());
        book.setAuthor(blankToNull(r.author()));
        book.setCategory(blankToNull(r.category()));
        book.setReview(blankToNull(r.review()));
        book.setRating(r.rating() == null ? null : r.rating().shortValue());

        Integer total = r.totalPages();
        if (total != null && book.getCurrentPage() > total) {
            throw new BusinessRuleException("Total pages cannot be lower than the pages you have already read ("
                    + book.getCurrentPage() + ")");
        }
        book.setTotalPages(total);

        LocalDate today = LocalDate.now(clock);
        BookStatus status = r.status() != null ? r.status() : (creating ? BookStatus.PLANNED : book.getStatus());
        LocalDate started;
        LocalDate finished;
        switch (status) {
            case PLANNED -> {
                book.setCurrentPage(0);
                started = null;
                finished = null;
            }
            case READING -> {
                started = firstNonNull(r.startedOn(), book.getStartedOn(), today);
                finished = null;
            }
            default -> { // COMPLETED
                started = firstNonNull(r.startedOn(), book.getStartedOn(), null);
                finished = firstNonNull(r.finishedOn(), book.getFinishedOn(), today);
                if (total != null) {
                    book.setCurrentPage(total);
                }
            }
        }
        if (started != null && finished != null && finished.isBefore(started)) {
            throw new BusinessRuleException("The finish date cannot be before the start date");
        }
        book.setStatus(status);
        book.setStartedOn(started);
        book.setFinishedOn(finished);
    }

    private void logProgress(Book book, int pageBefore) {
        int delta = book.getCurrentPage() - pageBefore;
        if (delta != 0) {
            progress.save(new ReadingProgress(book.getId(), book.getOwnerId(), book.getCurrentPage(), delta,
                    Instant.now(clock).truncatedTo(ChronoUnit.MICROS)));
        }
    }

    /** Verifies the cover is the caller's own book cover and not already used by another book. */
    private UUID checkCover(UUID ownerId, Book book, UUID coverFileId) {
        if (coverFileId == null || coverFileId.equals(book.getCoverFileId())) {
            return coverFileId;
        }
        files.requireOwnedWithPurpose(ownerId, coverFileId, FilePurpose.BOOK_COVER);
        if (books.existsByCoverFileIdAndIdNot(coverFileId, book.getId())) {
            throw new ConflictException("That image is already the cover of another book");
        }
        return coverFileId;
    }

    @SafeVarargs
    private static <T> T firstNonNull(T... values) {
        for (T v : values) {
            if (v != null) {
                return v;
            }
        }
        return null;
    }

    /** PostgreSQL text cannot hold NUL; strip it rather than fail with a 500. */
    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }

    private static String blankToNull(String s) {
        String c = clean(s).strip();
        return c.isEmpty() ? null : c;
    }
}
