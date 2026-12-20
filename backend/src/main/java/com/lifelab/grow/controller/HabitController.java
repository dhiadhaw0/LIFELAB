package com.lifelab.grow.controller;

import com.lifelab.grow.dto.HabitLogRequest;
import com.lifelab.grow.dto.HabitRequest;
import com.lifelab.grow.dto.HabitResponse;
import com.lifelab.grow.service.HabitService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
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

/**
 * Daily habits. {@code today} is the caller's own calendar date (accepted within a day of the server's), because "done
 * today" and "this week" belong to the user's calendar, not to the server's time zone.
 */
@RestController
@RequestMapping("/api/v1/habits")
@Tag(name = "Grow")
public class HabitController {

    private final HabitService habits;

    public HabitController(HabitService habits) {
        this.habits = habits;
    }

    @Operation(summary = "My habits (active ones, or the archived ones) with this week's count and current streak")
    @GetMapping
    public List<HabitResponse> list(@RequestParam(defaultValue = "false") boolean archived,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return habits.list(CurrentUser.id(), archived, today);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HabitResponse create(@Valid @RequestBody HabitRequest request,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return habits.create(CurrentUser.id(), request, today);
    }

    @GetMapping("/{id}")
    public HabitResponse get(@PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return habits.get(CurrentUser.id(), id, today);
    }

    @Operation(summary = "Replace a habit's details, or archive it. `version` is required (409 when stale)")
    @PutMapping("/{id}")
    public HabitResponse update(@PathVariable UUID id, @Valid @RequestBody HabitRequest request,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return habits.update(CurrentUser.id(), id, request, today);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        habits.delete(CurrentUser.id(), id);
    }

    @Operation(summary = "Mark a day as done (today by default). Marking it again changes nothing")
    @PostMapping("/{id}/logs")
    public HabitResponse log(@PathVariable UUID id, @RequestBody(required = false) HabitLogRequest request,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return habits.log(CurrentUser.id(), id, request == null ? null : request.date(), today);
    }

    @Operation(summary = "Take the mark off a day")
    @DeleteMapping("/{id}/logs/{date}")
    public HabitResponse unlog(@PathVariable UUID id, @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return habits.unlog(CurrentUser.id(), id, date, today);
    }
}
