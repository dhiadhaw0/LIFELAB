package com.lifelab.inspire.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.inspire.dto.IdeaPinRequest;
import com.lifelab.inspire.dto.IdeaRequest;
import com.lifelab.inspire.dto.IdeaResponse;
import com.lifelab.inspire.dto.IdeaStatusRequest;
import com.lifelab.inspire.model.IdeaArea;
import com.lifelab.inspire.model.IdeaStatus;
import com.lifelab.inspire.service.IdeaService;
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

/** The Idea Box. Private to its owner: nothing here is ever public. */
@RestController
@RequestMapping("/api/v1/ideas")
@Tag(name = "Inspire")
public class IdeaController {

    private final IdeaService ideas;

    public IdeaController(IdeaService ideas) {
        this.ideas = ideas;
    }

    @Operation(summary = "My ideas: pinned first, then the most recently touched. Filter by status and area; q searches title and note")
    @GetMapping
    public PageResponse<IdeaResponse> list(@RequestParam(required = false) IdeaStatus status, @RequestParam(required = false) IdeaArea area,
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ideas.list(CurrentUser.id(), status, area, q, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IdeaResponse create(@Valid @RequestBody IdeaRequest request) {
        return ideas.create(CurrentUser.id(), request);
    }

    @GetMapping("/{id}")
    public IdeaResponse get(@PathVariable UUID id) {
        return ideas.get(CurrentUser.id(), id);
    }

    @Operation(summary = "Replace an idea's details. `version` is required (409 when stale)")
    @PutMapping("/{id}")
    public IdeaResponse update(@PathVariable UUID id, @Valid @RequestBody IdeaRequest request) {
        return ideas.update(CurrentUser.id(), id, request);
    }

    @PutMapping("/{id}/status")
    public IdeaResponse status(@PathVariable UUID id, @Valid @RequestBody IdeaStatusRequest request) {
        return ideas.setStatus(CurrentUser.id(), id, request.status());
    }

    @PutMapping("/{id}/pin")
    public IdeaResponse pin(@PathVariable UUID id, @Valid @RequestBody IdeaPinRequest request) {
        return ideas.setPinned(CurrentUser.id(), id, request.pinned());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        ideas.delete(CurrentUser.id(), id);
    }
}
