package com.lifelab.grow.controller;

import com.lifelab.grow.dto.MoodRequest;
import com.lifelab.grow.dto.MoodResponse;
import com.lifelab.grow.service.MoodService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The daily check-in. For personal reflection only: it is not a medical tool and never public. */
@RestController
@RequestMapping("/api/v1/mood")
@Tag(name = "Grow")
public class MoodController {

    private final MoodService moods;

    public MoodController(MoodService moods) {
        this.moods = moods;
    }

    @Operation(summary = "My check-ins from one day to another, oldest first (the last 30 days by default, at most 366 days)")
    @GetMapping
    public List<MoodResponse> range(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return moods.range(CurrentUser.id(), from, to, today);
    }

    @Operation(summary = "Save the check-in of a day (replaces any earlier one for that day)")
    @PutMapping("/{date}")
    public MoodResponse save(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Valid @RequestBody MoodRequest request) {
        return moods.save(CurrentUser.id(), date, request);
    }

    @DeleteMapping("/{date}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        moods.delete(CurrentUser.id(), date);
    }
}
