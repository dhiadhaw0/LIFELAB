package com.lifelab.journey.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.journey.Moment;
import com.lifelab.common.journey.MomentKind;
import com.lifelab.common.journey.MomentSource;
import com.lifelab.journey.dto.LifeMomentRequest;
import com.lifelab.journey.dto.MomentResponse;
import com.lifelab.journey.entity.LifeMoment;
import com.lifelab.journey.repository.LifeMomentRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The moments a person writes on their own timeline. They are also a {@link MomentSource}, like any module's milestones. */
@Service
public class LifeMomentService implements MomentSource {

    static final int MAX_PER_USER = 2000;

    private final LifeMomentRepository moments;
    private final Clock clock;

    public LifeMomentService(LifeMomentRepository moments, Clock clock) {
        this.moments = moments;
        this.clock = clock;
    }

    @Transactional
    public MomentResponse create(UUID ownerId, LifeMomentRequest r) {
        requireNotInFuture(r.date());
        if (moments.countByOwnerId(ownerId) >= MAX_PER_USER) {
            throw new BusinessRuleException("You can keep up to " + MAX_PER_USER + " moments of your own");
        }
        LifeMoment m = new LifeMoment(ownerId, clean(r.title()).strip(), r.date());
        m.setNote(note(r.note()));
        moments.saveAndFlush(m);
        return response(m);
    }

    @Transactional
    public MomentResponse update(UUID ownerId, UUID id, LifeMomentRequest r) {
        if (r.version() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "version is required");
        }
        LifeMoment m = owned(ownerId, id);
        if (m.getVersion() != r.version()) {
            throw new ConflictException("This moment was changed somewhere else. Reload to see the latest version.");
        }
        requireNotInFuture(r.date());
        m.setTitle(clean(r.title()).strip());
        m.setNote(note(r.note()));
        m.setMomentDate(r.date());
        moments.saveAndFlush(m);
        return response(m);
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        moments.delete(owned(ownerId, id));
    }

    // ---------- timeline source ----------

    @Override
    public MomentKind kind() {
        return MomentKind.LIFE_MOMENT;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Moment> latest(UUID ownerId, LocalDate from, LocalDate to, int limit) {
        return moments.between(ownerId, from, to, PageRequest.of(0, limit)).stream()
                .map(m -> new Moment(kind(), m.getId(), m.getMomentDate(), m.getTitle(), m.getNote(), m.getVersion()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long count(UUID ownerId, LocalDate from, LocalDate to) {
        return moments.countBetween(ownerId, from, to);
    }

    private static MomentResponse response(LifeMoment m) {
        return new MomentResponse(MomentKind.LIFE_MOMENT, MomentKind.LIFE_MOMENT.module(), m.getId(), m.getMomentDate(), m.getTitle(),
                m.getNote(), m.getVersion());
    }

    /** A moment is something that happened: any day up to the end of tomorrow somewhere on Earth, never further. */
    private void requireNotInFuture(LocalDate date) {
        if (date.isAfter(LocalDate.now(clock).plusDays(1))) {
            throw new BusinessRuleException("A moment cannot be dated in the future");
        }
    }

    private LifeMoment owned(UUID ownerId, UUID id) {
        return moments.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Moment"));
    }

    private static String note(String note) {
        String n = clean(note).strip();
        return n.isEmpty() ? null : n;
    }

    /** PostgreSQL text cannot hold NUL; strip it rather than fail with a 500. */
    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }
}
