package com.lifelab.inspire.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.inspire.dto.CatalogEntryResponse;
import com.lifelab.inspire.dto.ChallengeRequest;
import com.lifelab.inspire.dto.ChallengeResponse;
import com.lifelab.inspire.dto.ChallengeStatusRequest;
import com.lifelab.inspire.dto.ChallengeSummary;
import com.lifelab.inspire.dto.DayRequest;
import com.lifelab.inspire.model.ChallengeStatus;
import com.lifelab.inspire.service.ChallengeService;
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

/** Creative challenges. Private to their owner. {@code today} is always the caller's own calendar day. */
@RestController
@RequestMapping("/api/v1/challenges")
@Tag(name = "Inspire")
public class ChallengeController {

    private final ChallengeService challenges;

    public ChallengeController(ChallengeService challenges) {
        this.challenges = challenges;
    }

    @Operation(summary = "Ready-made challenges with a prompt for each day")
    @GetMapping("/catalog")
    public List<CatalogEntryResponse> catalog() {
        return challenges.catalog();
    }

    @GetMapping
    public PageResponse<ChallengeSummary> list(@RequestParam(required = false) ChallengeStatus status, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return challenges.list(CurrentUser.id(), status, page, size);
    }

    @Operation(summary = "Start a challenge from the catalogue (catalogKey) or of your own (title and totalDays, 3 to 60). At most 5 at a time")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChallengeResponse start(@Valid @RequestBody ChallengeRequest request) {
        return challenges.start(CurrentUser.id(), request);
    }

    @GetMapping("/{id}")
    public ChallengeResponse get(@PathVariable UUID id, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return challenges.get(CurrentUser.id(), id, today);
    }

    @Operation(summary = "Tick day {number} as done (again only replaces the note). A day that has not come yet is refused. The last day completes it")
    @PutMapping("/{id}/days/{number}")
    public ChallengeResponse markDay(@PathVariable UUID id, @PathVariable int number, @Valid @RequestBody DayRequest request) {
        return challenges.markDay(CurrentUser.id(), id, number, request);
    }

    @DeleteMapping("/{id}/days/{number}")
    public ChallengeResponse unmarkDay(@PathVariable UUID id, @PathVariable int number,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return challenges.unmarkDay(CurrentUser.id(), id, number, today);
    }

    @Operation(summary = "Let a challenge go (LET_GO) or pick it up again (ACTIVE). COMPLETED cannot be chosen")
    @PutMapping("/{id}/status")
    public ChallengeResponse status(@PathVariable UUID id, @Valid @RequestBody ChallengeStatusRequest request) {
        return challenges.setStatus(CurrentUser.id(), id, request.status(), request.today());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        challenges.delete(CurrentUser.id(), id);
    }
}
