package com.lifelab.journey.controller;

import com.lifelab.common.journey.MomentKind;
import com.lifelab.common.response.PageResponse;
import com.lifelab.journey.dto.LifeMomentRequest;
import com.lifelab.journey.dto.MomentResponse;
import com.lifelab.journey.dto.RecapResponse;
import com.lifelab.journey.service.JourneyService;
import com.lifelab.journey.service.LifeMomentService;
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

/** My Life Journey: the timeline of milestones across every module, a recap of a month or a year, and my own moments. */
@RestController
@RequestMapping("/api/v1/journey")
@Tag(name = "Journey")
public class JourneyController {

    private final JourneyService journey;
    private final LifeMomentService lifeMoments;

    public JourneyController(JourneyService journey, LifeMomentService lifeMoments) {
        this.journey = journey;
        this.lifeMoments = lifeMoments;
    }

    @Operation(summary = "My timeline, newest first. Filter by module and by dates (from and to are inclusive)")
    @GetMapping
    public PageResponse<MomentResponse> timeline(@RequestParam(required = false) MomentKind.Module module,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return journey.timeline(CurrentUser.id(), module, from, to, page, size);
    }

    @Operation(summary = "A recap of a month, or of a whole year when month is absent. year defaults to this year")
    @GetMapping("/recap")
    public RecapResponse recap(@RequestParam(required = false) Integer year, @RequestParam(required = false) Integer month) {
        return journey.recap(CurrentUser.id(), year, month);
    }

    @Operation(summary = "Add a moment of my own to the timeline")
    @PostMapping("/moments")
    @ResponseStatus(HttpStatus.CREATED)
    public MomentResponse create(@Valid @RequestBody LifeMomentRequest request) {
        return lifeMoments.create(CurrentUser.id(), request);
    }

    @Operation(summary = "Replace one of my own moments. `version` is required (409 when stale)")
    @PutMapping("/moments/{id}")
    public MomentResponse update(@PathVariable UUID id, @Valid @RequestBody LifeMomentRequest request) {
        return lifeMoments.update(CurrentUser.id(), id, request);
    }

    @DeleteMapping("/moments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        lifeMoments.delete(CurrentUser.id(), id);
    }
}
