package com.lifelab.connect.controller;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.response.PageResponse;
import com.lifelab.connect.dto.BookmarkEntry;
import com.lifelab.connect.dto.TargetRequest;
import com.lifelab.connect.service.BookmarkService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** My bookmarks. Private to me: nobody else can see what I keep. */
@RestController
@RequestMapping("/api/v1/bookmarks")
@Tag(name = "Connect")
public class BookmarkController {

    private final BookmarkService bookmarks;

    public BookmarkController(BookmarkService bookmarks) {
        this.bookmarks = bookmarks;
    }

    @Operation(summary = "My bookmarks, newest first. One that is no longer public stays listed as unavailable so it can be removed")
    @GetMapping
    public PageResponse<BookmarkEntry> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return bookmarks.list(CurrentUser.id(), page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@Valid @RequestBody TargetRequest request) {
        bookmarks.add(CurrentUser.id(), request.targetType(), request.targetId());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@RequestParam ContentType targetType, @RequestParam UUID targetId) {
        bookmarks.remove(CurrentUser.id(), targetType, targetId);
    }
}
