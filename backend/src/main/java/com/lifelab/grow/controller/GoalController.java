package com.lifelab.grow.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.grow.dto.GoalRequest;
import com.lifelab.grow.dto.GoalResponse;
import com.lifelab.grow.dto.GoalStatusRequest;
import com.lifelab.grow.dto.GoalSummary;
import com.lifelab.grow.dto.MilestoneRequest;
import com.lifelab.grow.dto.MilestoneResponse;
import com.lifelab.grow.model.GoalStatus;
import com.lifelab.grow.service.GoalService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Personal goals and their steps. Private to their owner: nothing here is ever public. */
@RestController
@RequestMapping("/api/v1/goals")
@Tag(name = "Grow")
public class GoalController {

    private final GoalService goals;

    public GoalController(GoalService goals) {
        this.goals = goals;
    }

    @Operation(summary = "List my goals, most recently touched first")
    @GetMapping
    public PageResponse<GoalSummary> list(@RequestParam(required = false) GoalStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return goals.list(CurrentUser.id(), status, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalResponse create(@Valid @RequestBody GoalRequest request) {
        return goals.create(CurrentUser.id(), request);
    }

    @GetMapping("/{id}")
    public GoalResponse get(@PathVariable UUID id) {
        return goals.get(CurrentUser.id(), id);
    }

    @Operation(summary = "Replace a goal's details. `version` is required (409 when stale)")
    @PutMapping("/{id}")
    public GoalResponse update(@PathVariable UUID id, @Valid @RequestBody GoalRequest request) {
        return goals.update(CurrentUser.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        goals.delete(CurrentUser.id(), id);
    }

    @Operation(summary = "Change the status: active, achieved, paused or let go")
    @PutMapping("/{id}/status")
    public GoalResponse status(@PathVariable UUID id, @Valid @RequestBody GoalStatusRequest request) {
        return goals.setStatus(CurrentUser.id(), id, request.status());
    }

    @PostMapping("/{id}/milestones")
    @ResponseStatus(HttpStatus.CREATED)
    public MilestoneResponse addMilestone(@PathVariable UUID id, @Valid @RequestBody MilestoneRequest request) {
        return goals.addMilestone(CurrentUser.id(), id, request);
    }

    @PutMapping("/{id}/milestones/{milestoneId}")
    public MilestoneResponse updateMilestone(@PathVariable UUID id, @PathVariable UUID milestoneId,
            @Valid @RequestBody MilestoneRequest request) {
        return goals.updateMilestone(CurrentUser.id(), id, milestoneId, request);
    }

    @DeleteMapping("/{id}/milestones/{milestoneId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMilestone(@PathVariable UUID id, @PathVariable UUID milestoneId) {
        goals.deleteMilestone(CurrentUser.id(), id, milestoneId);
    }
}
