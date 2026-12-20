package com.lifelab.create.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.create.dto.CategoryCount;
import com.lifelab.create.dto.MonthCount;
import com.lifelab.create.dto.ProjectFilter;
import com.lifelab.create.dto.ProjectRequest;
import com.lifelab.create.dto.ProjectResponse;
import com.lifelab.create.dto.ProjectStats;
import com.lifelab.create.dto.ProjectSummary;
import com.lifelab.create.entity.Project;
import com.lifelab.create.entity.ProjectImage;
import com.lifelab.create.mapper.CreateMapper;
import com.lifelab.create.model.ProjectSortField;
import com.lifelab.create.model.ProjectStatus;
import com.lifelab.create.repository.ProjectImageRepository;
import com.lifelab.create.repository.ProjectMaterialRepository;
import com.lifelab.create.repository.ProjectRepository;
import com.lifelab.create.repository.ProjectSpecifications;
import com.lifelab.create.repository.ProjectStepRepository;
import com.lifelab.storage.model.FilePurpose;
import com.lifelab.storage.service.FileService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creative projects. Every operation is scoped to the owner; another user's project is always "not found".
 * How status, progress and dates relate is decided by {@link ProjectLifecycle}.
 */
@Service
public class ProjectService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ProjectRepository projects;
    private final ProjectStepRepository steps;
    private final ProjectMaterialRepository materials;
    private final ProjectImageRepository images;
    private final ProjectLifecycle lifecycle;
    private final FileService files;
    private final CreateMapper mapper;
    private final Clock clock;

    public ProjectService(ProjectRepository projects, ProjectStepRepository steps, ProjectMaterialRepository materials,
            ProjectImageRepository images, ProjectLifecycle lifecycle, FileService files, CreateMapper mapper, Clock clock) {
        this.projects = projects;
        this.steps = steps;
        this.materials = materials;
        this.images = images;
        this.lifecycle = lifecycle;
        this.files = files;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProjectSummary> list(UUID ownerId, ProjectFilter filter, String sort, boolean ascending, int page, int size) {
        ProjectSortField field = ProjectSortField.parse(sort);
        Sort.Order order = new Sort.Order(ascending ? Sort.Direction.ASC : Sort.Direction.DESC, field.property());
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(order, new Sort.Order(Sort.Direction.DESC, "id")));
        var spec = ProjectSpecifications.of(ownerId, filter.status(), filter.category(), filter.difficulty(), filter.query());
        var found = projects.findAll(spec, pageable);
        Map<UUID, ProjectStepRepository.StepCounts> counts = countsFor(found.getContent());
        return PageResponse.from(found, p -> summary(p, counts));
    }

    @Transactional(readOnly = true)
    public ProjectResponse get(UUID ownerId, UUID id) {
        return detail(owned(ownerId, id));
    }

    @Transactional
    public ProjectResponse create(UUID ownerId, ProjectRequest r) {
        Project project = new Project(ownerId, clean(r.title()).strip());
        apply(project, r);
        project.setCoverFileId(checkCover(ownerId, project, r.coverFileId()));
        ProjectStatus target = r.status() != null ? r.status() : ProjectStatus.PLANNED;
        if (target != ProjectStatus.PLANNED) {
            lifecycle.changeStatus(project, target, r.completedOn());
            applyManualProgress(project, r.progressPercent());
        }
        checkDates(project);
        projects.saveAndFlush(project);
        return detail(project);
    }

    @Transactional
    public ProjectResponse update(UUID ownerId, UUID id, ProjectRequest r) {
        if (r.version() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "version is required");
        }
        Project project = owned(ownerId, id);
        if (project.getVersion() != r.version()) {
            throw new ConflictException("This was changed somewhere else. Reload to see the latest version.");
        }
        apply(project, r);

        UUID oldCover = project.getCoverFileId();
        UUID newCover = checkCover(ownerId, project, r.coverFileId());
        project.setCoverFileId(newCover);

        ProjectStatus target = r.status() != null ? r.status() : project.getStatus();
        if (target != project.getStatus()) {
            lifecycle.changeStatus(project, target, r.completedOn());
        } else if (target == ProjectStatus.COMPLETED && r.completedOn() != null) {
            lifecycle.changeStatus(project, target, r.completedOn()); // only moves the completion date
        }
        applyManualProgress(project, r.progressPercent());
        checkDates(project);
        projects.saveAndFlush(project);

        if (oldCover != null && !Objects.equals(oldCover, newCover)) {
            files.delete(ownerId, oldCover); // a cover belongs to exactly one project
        }
        return detail(project);
    }

    @Transactional
    public ProjectResponse setStatus(UUID ownerId, UUID id, ProjectStatus target) {
        Project project = owned(ownerId, id);
        if (target != project.getStatus()) {
            lifecycle.changeStatus(project, target, null);
            projects.saveAndFlush(project);
        }
        return detail(project);
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        Project project = owned(ownerId, id);
        UUID cover = project.getCoverFileId();
        List<UUID> photos = images.findAllByProjectIdOrderByCreatedAtAscIdAsc(id).stream().map(ProjectImage::getFileId).toList();
        projects.delete(project); // steps, materials and photo rows go with it (ON DELETE CASCADE)
        projects.flush();
        if (cover != null) {
            files.delete(ownerId, cover);
        }
        photos.forEach(f -> files.delete(ownerId, f));
    }

    @Transactional(readOnly = true)
    public List<CategoryCount> categories(UUID ownerId) {
        return projects.categoryCounts(ownerId).stream().map(c -> new CategoryCount(c.getCategory(), c.getCount())).toList();
    }

    @Transactional(readOnly = true)
    public ProjectStats stats(UUID ownerId) {
        Map<ProjectStatus, Long> byStatus = new EnumMap<>(ProjectStatus.class);
        projects.countByStatus(ownerId).forEach(r -> byStatus.put(r.getStatus(), r.getCount()));
        long planned = byStatus.getOrDefault(ProjectStatus.PLANNED, 0L);
        long inProgress = byStatus.getOrDefault(ProjectStatus.IN_PROGRESS, 0L);
        long paused = byStatus.getOrDefault(ProjectStatus.PAUSED, 0L);
        long completed = byStatus.getOrDefault(ProjectStatus.COMPLETED, 0L);

        LocalDate today = LocalDate.now(clock);
        YearMonth from = YearMonth.from(today).minusMonths(11);
        Map<YearMonth, Long> perMonth = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            perMonth.put(from.plusMonths(i), 0L);
        }
        long completedThisYear = 0;
        LocalDate yearStart = today.withDayOfYear(1);
        LocalDate since = yearStart.isBefore(from.atDay(1)) ? yearStart : from.atDay(1);
        for (LocalDate d : projects.completedSince(ownerId, since)) {
            if (d.getYear() == today.getYear()) {
                completedThisYear++;
            }
            perMonth.computeIfPresent(YearMonth.from(d), (k, v) -> v + 1);
        }

        List<Project> active = projects.findTop5ByOwnerIdAndStatusOrderByUpdatedAtDesc(ownerId, ProjectStatus.IN_PROGRESS);
        Map<UUID, ProjectStepRepository.StepCounts> counts = countsFor(active);
        List<MonthCount> months = new ArrayList<>();
        perMonth.forEach((m, c) -> months.add(new MonthCount(m.toString(), c)));

        return new ProjectStats(planned + inProgress + paused + completed, planned, inProgress, paused, completed,
                completedThisYear, images.countByOwnerId(ownerId),
                active.stream().map(p -> summary(p, counts)).toList(), months, categories(ownerId));
    }

    // ---- helpers ----

    private Project owned(UUID ownerId, UUID id) {
        return projects.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Project"));
    }

    private ProjectResponse detail(Project project) {
        UUID id = project.getId();
        return mapper.toResponse(project,
                steps.findAllByProjectIdOrderByPositionAscCreatedAtAsc(id),
                materials.findAllByProjectIdOrderByCreatedAtAscIdAsc(id),
                images.findAllByProjectIdOrderByCreatedAtAscIdAsc(id));
    }

    private Map<UUID, ProjectStepRepository.StepCounts> countsFor(Collection<Project> list) {
        if (list.isEmpty()) {
            return Map.of();
        }
        return steps.countsFor(list.stream().map(Project::getId).toList()).stream()
                .collect(Collectors.toMap(ProjectStepRepository.StepCounts::getProjectId, Function.identity()));
    }

    private ProjectSummary summary(Project p, Map<UUID, ProjectStepRepository.StepCounts> counts) {
        var c = counts.get(p.getId());
        return mapper.toSummary(p, c == null ? 0 : c.getTotal(), c == null ? 0 : c.getDone());
    }

    /** The editable fields that do not involve the status. Optional fields that are absent are cleared. */
    private void apply(Project project, ProjectRequest r) {
        project.setTitle(clean(r.title()).strip());
        project.setDescription(blankToNull(r.description()));
        project.setCategory(blankToNull(r.category()));
        project.setDifficulty(r.difficulty());
        project.setNotes(blankToNull(r.notes()));
        project.setFinalResult(blankToNull(r.finalResult()));
        project.setEstimatedBudget(r.estimatedBudget());
        if (r.budgetCurrency() != null) {
            project.setBudgetCurrency(r.budgetCurrency().toUpperCase(Locale.ROOT));
        }
        if (r.startDate() != null && r.targetDate() != null && r.targetDate().isBefore(r.startDate())) {
            throw new BusinessRuleException("The expected completion date cannot be before the start date");
        }
        project.setStartDate(r.startDate());
        project.setTargetDate(r.targetDate());
    }

    private static void checkDates(Project p) {
        if (p.getStartDate() != null && p.getCompletedOn() != null && p.getCompletedOn().isBefore(p.getStartDate())) {
            throw new BusinessRuleException("The completion date cannot be before the start date");
        }
    }

    /**
     * A hand-set percentage is honoured only while nothing else determines it: planned is 0, completed is 100 and a
     * project with steps follows them.
     */
    private void applyManualProgress(Project project, Integer percent) {
        boolean manual = project.getStatus() == ProjectStatus.IN_PROGRESS || project.getStatus() == ProjectStatus.PAUSED;
        if (percent != null && manual && steps.countByProjectId(project.getId()) == 0) {
            project.setProgressPercent(percent.shortValue());
        }
    }

    /** Verifies the cover is the caller's own project cover and not already used by another project. */
    private UUID checkCover(UUID ownerId, Project project, UUID coverFileId) {
        if (coverFileId == null || coverFileId.equals(project.getCoverFileId())) {
            return coverFileId;
        }
        files.requireOwnedWithPurpose(ownerId, coverFileId, FilePurpose.PROJECT_COVER);
        if (projects.existsByCoverFileIdAndIdNot(coverFileId, project.getId())) {
            throw new ConflictException("That image is already the cover of another project");
        }
        return coverFileId;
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
