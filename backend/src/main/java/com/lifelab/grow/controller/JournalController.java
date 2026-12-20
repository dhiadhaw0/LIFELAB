package com.lifelab.grow.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.grow.dto.JournalRequest;
import com.lifelab.grow.dto.JournalResponse;
import com.lifelab.grow.model.JournalKind;
import com.lifelab.grow.service.JournalService;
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

/** Reflections, gratitude, daily achievements and activities. Private to their owner: nothing here is ever public. */
@RestController
@RequestMapping("/api/v1/journal")
@Tag(name = "Grow")
public class JournalController {

    private final JournalService journal;

    public JournalController(JournalService journal) {
        this.journal = journal;
    }

    @Operation(summary = "List my entries, newest day first, with filtering and search")
    @GetMapping
    public PageResponse<JournalResponse> list(@RequestParam(required = false) JournalKind kind,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return journal.list(CurrentUser.id(), kind, query, from, to, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JournalResponse create(@Valid @RequestBody JournalRequest request) {
        return journal.create(CurrentUser.id(), request);
    }

    @GetMapping("/{id}")
    public JournalResponse get(@PathVariable UUID id) {
        return journal.get(CurrentUser.id(), id);
    }

    @Operation(summary = "Replace an entry. `version` is required (409 when stale)")
    @PutMapping("/{id}")
    public JournalResponse update(@PathVariable UUID id, @Valid @RequestBody JournalRequest request) {
        return journal.update(CurrentUser.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        journal.delete(CurrentUser.id(), id);
    }
}
