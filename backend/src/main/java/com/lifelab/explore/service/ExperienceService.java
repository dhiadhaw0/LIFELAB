package com.lifelab.explore.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.explore.dto.AuthorResponse;
import com.lifelab.explore.dto.CategoryCount;
import com.lifelab.explore.dto.ExperienceFilter;
import com.lifelab.explore.dto.ExperienceRequest;
import com.lifelab.explore.dto.ExperienceResponse;
import com.lifelab.explore.dto.ExperienceStats;
import com.lifelab.explore.dto.ExperienceSummary;
import com.lifelab.explore.dto.MonthCount;
import com.lifelab.explore.entity.Experience;
import com.lifelab.explore.entity.ExperienceImage;
import com.lifelab.explore.mapper.ExploreMapper;
import com.lifelab.explore.model.ExperienceSortField;
import com.lifelab.explore.model.ExperienceStatus;
import com.lifelab.explore.model.Visibility;
import com.lifelab.explore.repository.ExperienceImageRepository;
import com.lifelab.explore.repository.ExperienceRepository;
import com.lifelab.explore.repository.ExperienceSpecifications;
import com.lifelab.storage.dto.FileUrls;
import com.lifelab.storage.model.FileVisibility;
import com.lifelab.storage.service.FileService;
import com.lifelab.user.dto.UserAccount;
import com.lifelab.user.service.UserService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Places, activities and trips: wished for, planned or lived. Every write is scoped to the owner. The one read that
 * crosses users is {@link #get}: anyone may read a PUBLIC experience, and everything else is "not found".
 * While an experience is public its photos are public files too; making it private again makes them private.
 */
@Service
public class ExperienceService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ExperienceRepository experiences;
    private final ExperienceImageRepository images;
    private final FileService files;
    private final UserService users;
    private final ExploreMapper mapper;
    private final Clock clock;

    public ExperienceService(ExperienceRepository experiences, ExperienceImageRepository images, FileService files,
            UserService users, ExploreMapper mapper, Clock clock) {
        this.experiences = experiences;
        this.images = images;
        this.files = files;
        this.users = users;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<ExperienceSummary> list(UUID ownerId, ExperienceFilter filter, String sort, boolean ascending, int page,
            int size) {
        ExperienceSortField field = ExperienceSortField.parse(sort);
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
        var spec = ExperienceSpecifications.of(ownerId, filter.status(), filter.kind(), filter.category(), filter.favorite(),
                filter.visibility(), filter.query()).and(ExperienceSpecifications.orderedBy(field, ascending));
        var found = experiences.findAll(spec, pageable);
        Map<UUID, UUID> covers = coversFor(found.getContent());
        return PageResponse.from(found, e -> mapper.toSummary(e, covers.get(e.getId())));
    }

    /** @param viewerId the signed-in caller, or null for anonymous readers */
    @Transactional(readOnly = true)
    public ExperienceResponse get(UUID viewerId, UUID id) {
        Experience e = experiences.findById(id)
                .filter(x -> x.getVisibility() == Visibility.PUBLIC || x.getOwnerId().equals(viewerId))
                .orElseThrow(() -> ResourceNotFoundException.of("Experience"));
        return respond(e, e.getOwnerId().equals(viewerId));
    }

    @Transactional
    public ExperienceResponse create(UUID ownerId, ExperienceRequest r) {
        Experience e = new Experience(ownerId, clean(r.title()).strip());
        apply(e, r);
        if (r.kind() != null) {
            e.setKind(r.kind());
        }
        e.setFavorite(Boolean.TRUE.equals(r.favorite()));
        e.setVisibility(r.visibility() != null ? r.visibility() : Visibility.PRIVATE);
        applyStatus(e, r.status() != null ? r.status() : ExperienceStatus.WISHLIST, r.rating());
        experiences.saveAndFlush(e);
        return respond(e, true);
    }

    @Transactional
    public ExperienceResponse update(UUID ownerId, UUID id, ExperienceRequest r) {
        if (r.version() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "version is required");
        }
        Experience e = owned(ownerId, id);
        if (e.getVersion() != r.version()) {
            throw new ConflictException("This was changed somewhere else. Reload to see the latest version.");
        }
        apply(e, r);
        if (r.kind() != null) {
            e.setKind(r.kind());
        }
        if (r.favorite() != null) {
            e.setFavorite(r.favorite());
        }
        applyStatus(e, r.status() != null ? r.status() : e.getStatus(), r.rating());
        Visibility before = e.getVisibility();
        if (r.visibility() != null) {
            e.setVisibility(r.visibility());
        }
        experiences.saveAndFlush(e);
        if (before != e.getVisibility()) {
            syncPhotoVisibility(e);
        }
        return respond(e, true);
    }

    @Transactional
    public ExperienceResponse setStatus(UUID ownerId, UUID id, ExperienceStatus target) {
        Experience e = owned(ownerId, id);
        if (target != e.getStatus()) {
            applyStatus(e, target, null);
            experiences.saveAndFlush(e);
        }
        return respond(e, true);
    }

    @Transactional
    public ExperienceResponse setFavorite(UUID ownerId, UUID id, boolean favorite) {
        Experience e = owned(ownerId, id);
        if (e.isFavorite() != favorite) {
            e.setFavorite(favorite);
            experiences.saveAndFlush(e);
        }
        return respond(e, true);
    }

    @Transactional
    public ExperienceResponse setVisibility(UUID ownerId, UUID id, Visibility visibility) {
        Experience e = owned(ownerId, id);
        if (e.getVisibility() != visibility) {
            e.setVisibility(visibility);
            experiences.saveAndFlush(e);
            syncPhotoVisibility(e);
        }
        return respond(e, true);
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        Experience e = owned(ownerId, id);
        List<UUID> photos = images.findAllInOrder(id).stream().map(ExperienceImage::getFileId).toList();
        experiences.delete(e); // photo rows go with it (ON DELETE CASCADE)
        experiences.flush();
        photos.forEach(f -> files.delete(ownerId, f));
    }

    @Transactional(readOnly = true)
    public List<CategoryCount> categories(UUID ownerId) {
        return experiences.categoryCounts(ownerId).stream().map(c -> new CategoryCount(c.getCategory(), c.getCount())).toList();
    }

    @Transactional(readOnly = true)
    public ExperienceStats stats(UUID ownerId) {
        Map<ExperienceStatus, Long> byStatus = new EnumMap<>(ExperienceStatus.class);
        experiences.countByStatus(ownerId).forEach(r -> byStatus.put(r.getStatus(), r.getCount()));
        long wishlist = byStatus.getOrDefault(ExperienceStatus.WISHLIST, 0L);
        long planned = byStatus.getOrDefault(ExperienceStatus.PLANNED, 0L);
        long done = byStatus.getOrDefault(ExperienceStatus.DONE, 0L);

        LocalDate today = LocalDate.now(clock);
        YearMonth from = YearMonth.from(today).minusMonths(11);
        Map<YearMonth, Long> perMonth = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            perMonth.put(from.plusMonths(i), 0L);
        }
        long visitedThisYear = 0;
        LocalDate yearStart = today.withDayOfYear(1);
        LocalDate since = yearStart.isBefore(from.atDay(1)) ? yearStart : from.atDay(1);
        for (LocalDate d : experiences.visitedSince(ownerId, since)) {
            if (d.getYear() == today.getYear()) {
                visitedThisYear++;
            }
            perMonth.computeIfPresent(YearMonth.from(d), (k, v) -> v + 1);
        }

        List<Experience> upcoming = experiences.soonest(ownerId, ExperienceStatus.PLANNED, PageRequest.of(0, 5));
        List<Experience> recent = experiences.latest(ownerId, ExperienceStatus.DONE, PageRequest.of(0, 5));
        List<Experience> both = new ArrayList<>(upcoming);
        both.addAll(recent);
        Map<UUID, UUID> covers = coversFor(both);
        List<MonthCount> months = new ArrayList<>();
        perMonth.forEach((m, c) -> months.add(new MonthCount(m.toString(), c)));

        return new ExperienceStats(wishlist + planned + done, wishlist, planned, done,
                experiences.countByOwnerIdAndFavoriteTrue(ownerId), visitedThisYear, images.countByOwnerId(ownerId),
                upcoming.stream().map(e -> mapper.toSummary(e, covers.get(e.getId()))).toList(),
                recent.stream().map(e -> mapper.toSummary(e, covers.get(e.getId()))).toList(), months, categories(ownerId));
    }

    // ---- helpers ----

    private Experience owned(UUID ownerId, UUID id) {
        return experiences.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Experience"));
    }

    private ExperienceResponse respond(Experience e, boolean mine) {
        UserAccount a = users.getById(e.getOwnerId());
        return mapper.toResponse(e, images.findAllInOrder(e.getId()),
                new AuthorResponse(a.id(), a.displayName(), FileUrls.of(a.avatarFileId())), mine);
    }

    /** The cover photo of each experience: the flagged one, else the first. */
    private Map<UUID, UUID> coversFor(Collection<Experience> list) {
        if (list.isEmpty()) {
            return Map.of();
        }
        Map<UUID, UUID> covers = new HashMap<>();
        for (var row : images.coversFor(list.stream().map(Experience::getId).toList())) {
            covers.putIfAbsent(row.getExperienceId(), row.getFileId()); // rows arrive cover first
        }
        return covers;
    }

    /** Photos of a public experience are public files; of a private one, private files. */
    private void syncPhotoVisibility(Experience e) {
        FileVisibility target = e.getVisibility() == Visibility.PUBLIC ? FileVisibility.PUBLIC : FileVisibility.PRIVATE;
        images.findAllInOrder(e.getId()).forEach(i -> files.setVisibility(e.getOwnerId(), i.getFileId(), target));
    }

    /** The editable fields that do not involve the status. Optional fields that are absent are cleared. */
    private void apply(Experience e, ExperienceRequest r) {
        e.setTitle(clean(r.title()).strip());
        e.setDescription(blankToNull(r.description()));
        e.setTips(blankToNull(r.tips()));
        e.setLocation(blankToNull(r.location()));
        e.setCategory(blankToNull(r.category()));
        if ((r.latitude() == null) != (r.longitude() == null)) {
            throw new BusinessRuleException("Give both a latitude and a longitude, or neither");
        }
        e.setLatitude(r.latitude());
        e.setLongitude(r.longitude());
        if (r.endDate() != null && r.startDate() == null) {
            throw new BusinessRuleException("Add a start date before an end date");
        }
        if (r.startDate() != null && r.endDate() != null && r.endDate().isBefore(r.startDate())) {
            throw new BusinessRuleException("The end date cannot be before the start date");
        }
        e.setStartDate(r.startDate());
        e.setEndDate(r.endDate());
    }

    /**
     * A lived experience (DONE) has a start date (today when none was given) that is not in the future, and may carry a
     * rating. Any other status drops the rating: you cannot rate what you have not lived.
     */
    private void applyStatus(Experience e, ExperienceStatus target, Integer rating) {
        if (target == ExperienceStatus.DONE) {
            LocalDate today = LocalDate.now(clock);
            if (e.getStartDate() == null) {
                e.setStartDate(today);
            }
            if (e.getStartDate().isAfter(today) || (e.getEndDate() != null && e.getEndDate().isAfter(today))) {
                throw new BusinessRuleException("A visited experience cannot be dated in the future");
            }
            e.setRating(rating == null ? null : rating.shortValue());
        } else {
            e.setRating(null);
        }
        e.setStatus(target);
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
