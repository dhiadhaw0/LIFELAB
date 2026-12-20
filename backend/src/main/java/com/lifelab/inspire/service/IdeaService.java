package com.lifelab.inspire.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.inspire.dto.IdeaRequest;
import com.lifelab.inspire.dto.IdeaResponse;
import com.lifelab.inspire.entity.Idea;
import com.lifelab.inspire.model.IdeaArea;
import com.lifelab.inspire.model.IdeaStatus;
import com.lifelab.inspire.repository.IdeaRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The Idea Box: things a person wants to remember to write, read, make, visit or try. Private to its owner. */
@Service
public class IdeaService {

    static final int MAX_IDEAS = 2000;
    private static final int MAX_PAGE_SIZE = 50;

    private final IdeaRepository ideas;

    public IdeaService(IdeaRepository ideas) {
        this.ideas = ideas;
    }

    /** Pinned ideas first, then the most recently touched. {@code q} looks in the title and the note. */
    @Transactional(readOnly = true)
    public PageResponse<IdeaResponse> list(UUID ownerId, IdeaStatus status, IdeaArea area, String q, int page, int size) {
        Specification<Idea> spec = (root, query, cb) -> {
            List<Predicate> all = new ArrayList<>();
            all.add(cb.equal(root.get("ownerId"), ownerId));
            if (status != null) {
                all.add(cb.equal(root.get("status"), status));
            }
            if (area != null) {
                all.add(cb.equal(root.get("area"), area));
            }
            if (q != null && !q.isBlank()) {
                String like = "%" + q.strip().toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                all.add(cb.or(cb.like(cb.lower(root.get("title")), like, '\\'), cb.like(cb.lower(cb.coalesce(root.get("note"), "")), like, '\\')));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("pinned"), Sort.Order.desc("updatedAt"), Sort.Order.desc("id")));
        return PageResponse.from(ideas.findAll(spec, pageable), IdeaService::respond);
    }

    @Transactional(readOnly = true)
    public IdeaResponse get(UUID ownerId, UUID id) {
        return respond(owned(ownerId, id));
    }

    @Transactional
    public IdeaResponse create(UUID ownerId, IdeaRequest r) {
        if (ideas.countByOwnerId(ownerId) >= MAX_IDEAS) {
            throw new BusinessRuleException("You can keep at most " + MAX_IDEAS + " ideas. Shelve or delete some first");
        }
        Idea i = new Idea(ownerId, clean(r.title()).strip());
        apply(i, r);
        if (r.status() != null) {
            i.setStatus(r.status());
        }
        i.setPinned(Boolean.TRUE.equals(r.pinned()));
        ideas.saveAndFlush(i);
        return respond(i);
    }

    @Transactional
    public IdeaResponse update(UUID ownerId, UUID id, IdeaRequest r) {
        if (r.version() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "version is required");
        }
        Idea i = owned(ownerId, id);
        if (i.getVersion() != r.version()) {
            throw new ConflictException("This idea was changed somewhere else. Reload to see the latest version.");
        }
        apply(i, r);
        if (r.status() != null) {
            i.setStatus(r.status());
        }
        if (r.pinned() != null) {
            i.setPinned(r.pinned());
        }
        ideas.saveAndFlush(i);
        return respond(i);
    }

    @Transactional
    public IdeaResponse setStatus(UUID ownerId, UUID id, IdeaStatus status) {
        Idea i = owned(ownerId, id);
        i.setStatus(status);
        ideas.saveAndFlush(i);
        return respond(i);
    }

    @Transactional
    public IdeaResponse setPinned(UUID ownerId, UUID id, boolean pinned) {
        Idea i = owned(ownerId, id);
        i.setPinned(pinned);
        ideas.saveAndFlush(i);
        return respond(i);
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        ideas.delete(owned(ownerId, id));
    }

    private Idea owned(UUID ownerId, UUID id) {
        return ideas.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Idea"));
    }

    private static void apply(Idea i, IdeaRequest r) {
        i.setTitle(clean(r.title()).strip());
        String note = clean(r.note()).strip();
        i.setNote(note.isEmpty() ? null : note);
        i.setArea(r.area());
    }

    private static IdeaResponse respond(Idea i) {
        return new IdeaResponse(i.getId(), i.getTitle(), i.getNote(), i.getArea(), i.getStatus(), i.isPinned(), i.getVersion(),
                i.getCreatedAt(), i.getUpdatedAt());
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }
}
