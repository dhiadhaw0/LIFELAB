package com.lifelab.create.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.create.dto.StepRequest;
import com.lifelab.create.dto.StepResponse;
import com.lifelab.create.entity.Project;
import com.lifelab.create.entity.ProjectStep;
import com.lifelab.create.mapper.CreateMapper;
import com.lifelab.create.repository.ProjectRepository;
import com.lifelab.create.repository.ProjectStepRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The stages of a project. Ticking, adding or removing one moves the project's progress and status. */
@Service
public class ProjectStepService {

    static final int MAX_STEPS = 100;

    private final ProjectStepRepository steps;
    private final ProjectRepository projects;
    private final ProjectLifecycle lifecycle;
    private final CreateMapper mapper;
    private final Clock clock;

    public ProjectStepService(ProjectStepRepository steps, ProjectRepository projects, ProjectLifecycle lifecycle,
            CreateMapper mapper, Clock clock) {
        this.steps = steps;
        this.projects = projects;
        this.lifecycle = lifecycle;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public StepResponse create(UUID ownerId, UUID projectId, StepRequest r) {
        Project project = requireProject(ownerId, projectId);
        if (steps.countByProjectId(projectId) >= MAX_STEPS) {
            throw new BusinessRuleException("A project can have at most " + MAX_STEPS + " steps");
        }
        ProjectStep step = new ProjectStep(projectId, ownerId, steps.maxPosition(projectId) + 1,
                clean(r.title()).strip(), blankToNull(r.description()));
        step.setDone(Boolean.TRUE.equals(r.done()), Instant.now(clock));
        steps.saveAndFlush(step);
        lifecycle.onStepsChanged(project);
        projects.saveAndFlush(project);
        return mapper.toResponse(step);
    }

    @Transactional
    public StepResponse update(UUID ownerId, UUID projectId, UUID stepId, StepRequest r) {
        Project project = requireProject(ownerId, projectId);
        ProjectStep step = requireStep(ownerId, projectId, stepId);
        step.setTitle(clean(r.title()).strip());
        step.setDescription(blankToNull(r.description()));
        boolean wasDone = step.isDone();
        if (r.done() != null) {
            step.setDone(r.done(), Instant.now(clock));
        }
        steps.saveAndFlush(step);
        if (wasDone != step.isDone()) {
            lifecycle.onStepsChanged(project);
            projects.saveAndFlush(project);
        }
        return mapper.toResponse(step);
    }

    @Transactional
    public void delete(UUID ownerId, UUID projectId, UUID stepId) {
        Project project = requireProject(ownerId, projectId);
        ProjectStep step = requireStep(ownerId, projectId, stepId);
        steps.delete(step); // photos tied to the step stay in the gallery (the database clears their step)
        steps.flush();
        lifecycle.onStepsChanged(project);
        projects.saveAndFlush(project);
    }

    @Transactional
    public List<StepResponse> reorder(UUID ownerId, UUID projectId, List<UUID> orderedIds) {
        requireProject(ownerId, projectId);
        List<ProjectStep> current = steps.findAllByProjectIdOrderByPositionAscCreatedAtAsc(projectId);
        var expected = current.stream().map(ProjectStep::getId).collect(Collectors.toSet());
        if (orderedIds.size() != expected.size() || !new HashSet<>(orderedIds).equals(expected)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "The order must list exactly the steps of the project");
        }
        Map<UUID, ProjectStep> byId = current.stream().collect(Collectors.toMap(ProjectStep::getId, Function.identity()));
        for (int i = 0; i < orderedIds.size(); i++) {
            byId.get(orderedIds.get(i)).setPosition(i);
        }
        steps.flush();
        return steps.findAllByProjectIdOrderByPositionAscCreatedAtAsc(projectId).stream().map(mapper::toResponse).toList();
    }

    private Project requireProject(UUID ownerId, UUID projectId) {
        return projects.findByIdAndOwnerId(projectId, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Project"));
    }

    private ProjectStep requireStep(UUID ownerId, UUID projectId, UUID stepId) {
        return steps.findByIdAndProjectIdAndOwnerId(stepId, projectId, ownerId)
                .orElseThrow(() -> ResourceNotFoundException.of("Step"));
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }

    private static String blankToNull(String s) {
        String c = clean(s).strip();
        return c.isEmpty() ? null : c;
    }
}
