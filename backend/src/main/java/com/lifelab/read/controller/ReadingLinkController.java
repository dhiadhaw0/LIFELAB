package com.lifelab.read.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.read.dto.LinkRequest;
import com.lifelab.read.dto.LinkResponse;
import com.lifelab.read.dto.LinkUpdateRequest;
import com.lifelab.read.service.SavedLinkService;
import com.lifelab.security.CurrentUser;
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

/** External articles and URLs saved to read later. Private to the signed-in user. */
@RestController
@RequestMapping("/api/v1/reading-links")
@Tag(name = "Read")
public class ReadingLinkController {

    private final SavedLinkService links;

    public ReadingLinkController(SavedLinkService links) {
        this.links = links;
    }

    @GetMapping
    public PageResponse<LinkResponse> list(
            @RequestParam(required = false) Boolean read,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return links.list(CurrentUser.id(), read, query, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LinkResponse create(@Valid @RequestBody LinkRequest request) {
        return links.create(CurrentUser.id(), request);
    }

    @PutMapping("/{id}")
    public LinkResponse update(@PathVariable UUID id, @Valid @RequestBody LinkUpdateRequest request) {
        return links.update(CurrentUser.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        links.delete(CurrentUser.id(), id);
    }
}
