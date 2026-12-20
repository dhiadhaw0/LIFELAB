package com.lifelab.grow.controller;

import com.lifelab.grow.dto.ObjectiveRequest;
import com.lifelab.grow.dto.ObjectiveResponse;
import com.lifelab.grow.dto.WeekObjectives;
import com.lifelab.grow.service.ObjectiveService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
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

@RestController
@RequestMapping("/api/v1/objectives")
@Tag(name = "Grow")
public class ObjectiveController {

    private final ObjectiveService objectives;

    public ObjectiveController(ObjectiveService objectives) {
        this.objectives = objectives;
    }

    @Operation(summary = "The objectives of a week (any day of it; the current week by default)")
    @GetMapping
    public WeekObjectives week(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return objectives.week(CurrentUser.id(), week, today);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectiveResponse create(@Valid @RequestBody ObjectiveRequest request) {
        return objectives.create(CurrentUser.id(), request);
    }

    @Operation(summary = "Replace an objective's title and goal, tick it, or move it to another week")
    @PutMapping("/{id}")
    public ObjectiveResponse update(@PathVariable UUID id, @Valid @RequestBody ObjectiveRequest request) {
        return objectives.update(CurrentUser.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        objectives.delete(CurrentUser.id(), id);
    }
}
