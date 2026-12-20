package com.lifelab.grow.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.grow.dto.JournalRequest;
import com.lifelab.grow.dto.JournalResponse;
import com.lifelab.grow.entity.JournalEntry;
import com.lifelab.grow.mapper.GrowMapper;
import com.lifelab.grow.model.JournalKind;
import com.lifelab.grow.repository.JournalRepository;
import com.lifelab.grow.repository.JournalSpecifications;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reflections, gratitude, daily achievements and self-development activities. Always private. */
@Service
public class JournalService {

    private static final int MAX_PAGE_SIZE = 50;

    private final JournalRepository journal;
    private final GrowDates dates;
    private final GrowMapper mapper;

    public JournalService(JournalRepository journal, GrowDates dates, GrowMapper mapper) {
        this.journal = journal;
        this.dates = dates;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<JournalResponse> list(UUID ownerId, JournalKind kind, String query, LocalDate from, LocalDate to, int page,
            int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("entryDate"), Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return PageResponse.from(journal.findAll(JournalSpecifications.of(ownerId, kind, query, from, to), pageable), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public JournalResponse get(UUID ownerId, UUID id) {
        return mapper.toResponse(owned(ownerId, id));
    }

    @Transactional
    public JournalResponse create(UUID ownerId, JournalRequest r) {
        LocalDate date = r.entryDate() != null ? r.entryDate() : dates.serverToday();
        dates.requireNotInFuture(date, "An entry");
        JournalEntry e = new JournalEntry(ownerId, r.kind(), clean(r.content()).strip(), date);
        apply(e, r);
        journal.saveAndFlush(e);
        return mapper.toResponse(e);
    }

    @Transactional
    public JournalResponse update(UUID ownerId, UUID id, JournalRequest r) {
        if (r.version() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "version is required");
        }
        JournalEntry e = owned(ownerId, id);
        if (e.getVersion() != r.version()) {
            throw new ConflictException("This entry was changed somewhere else. Reload to see the latest version.");
        }
        if (r.entryDate() != null) {
            dates.requireNotInFuture(r.entryDate(), "An entry");
            e.setEntryDate(r.entryDate());
        }
        e.setKind(r.kind());
        e.setContent(clean(r.content()).strip());
        apply(e, r);
        journal.saveAndFlush(e);
        return mapper.toResponse(e);
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        journal.delete(owned(ownerId, id));
    }

    private void apply(JournalEntry e, JournalRequest r) {
        String title = clean(r.title()).strip();
        e.setTitle(title.isEmpty() ? null : title);
        // Time spent only makes sense for an activity; for the other kinds it is dropped rather than refused.
        e.setMinutes(r.kind() == JournalKind.ACTIVITY && r.minutes() != null ? Short.valueOf(r.minutes().shortValue()) : null);
    }

    private JournalEntry owned(UUID ownerId, UUID id) {
        return journal.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Entry"));
    }

    /** PostgreSQL text cannot hold NUL; strip it rather than fail with a 500. */
    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }
}
