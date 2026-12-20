package com.lifelab.read.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.read.dto.BookFilter;
import com.lifelab.read.dto.BookRequest;
import com.lifelab.read.dto.BookResponse;
import com.lifelab.read.dto.BookSummary;
import com.lifelab.read.dto.CategoryCount;
import com.lifelab.read.dto.NoteRequest;
import com.lifelab.read.dto.NoteResponse;
import com.lifelab.read.dto.ProgressRequest;
import com.lifelab.read.dto.ReadingStats;
import com.lifelab.read.model.BookStatus;
import com.lifelab.read.model.NoteType;
import com.lifelab.read.service.BookService;
import com.lifelab.read.service.ReadingNoteService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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

/** The reading library. Everything here is private to the signed-in user. */
@RestController
@RequestMapping("/api/v1/books")
@Tag(name = "Read")
public class BookController {

    private final BookService books;
    private final ReadingNoteService notes;

    public BookController(BookService books, ReadingNoteService notes) {
        this.books = books;
        this.notes = notes;
    }

    @Operation(summary = "List my books with filtering, search, sorting and paging")
    @GetMapping
    public PageResponse<BookSummary> list(
            @RequestParam(required = false) BookStatus status,
            @RequestParam(required = false) String category,
            @RequestParam(name = "q", required = false) String query,
            @Parameter(description = "Only books rated at least this many stars (1-5)")
            @RequestParam(required = false) Integer minRating,
            @Parameter(description = "updated | created | title | author | rating")
            @RequestParam(defaultValue = "updated") String sort,
            @RequestParam(defaultValue = "desc") String dir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return books.list(CurrentUser.id(), new BookFilter(status, category, query, minRating), sort,
                "asc".equalsIgnoreCase(dir), page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookResponse create(@Valid @RequestBody BookRequest request) {
        return books.create(CurrentUser.id(), request);
    }

    @GetMapping("/{id}")
    public BookResponse get(@PathVariable UUID id) {
        return books.get(CurrentUser.id(), id);
    }

    @Operation(summary = "Replace a book's details. `version` is required (409 when stale)")
    @PutMapping("/{id}")
    public BookResponse update(@PathVariable UUID id, @Valid @RequestBody BookRequest request) {
        return books.update(CurrentUser.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        books.delete(CurrentUser.id(), id);
    }

    @Operation(summary = "Set the current page; the status follows (start, finish, reopen)")
    @PutMapping("/{id}/progress")
    public BookResponse progress(@PathVariable UUID id, @Valid @RequestBody ProgressRequest request) {
        return books.updateProgress(CurrentUser.id(), id, request.currentPage());
    }

    @Operation(summary = "Reading dashboard: counts, pages, ratings, current reads, books finished per month")
    @GetMapping("/stats")
    public ReadingStats stats() {
        return books.stats(CurrentUser.id());
    }

    @Operation(summary = "My book categories with how many books each has")
    @GetMapping("/categories")
    public List<CategoryCount> categories() {
        return books.categories(CurrentUser.id());
    }

    // ---- notes and quotations ----

    @GetMapping("/{id}/notes")
    public List<NoteResponse> notes(@PathVariable UUID id, @RequestParam(required = false) NoteType type) {
        return notes.list(CurrentUser.id(), id, type);
    }

    @PostMapping("/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponse addNote(@PathVariable UUID id, @Valid @RequestBody NoteRequest request) {
        return notes.create(CurrentUser.id(), id, request);
    }

    @PutMapping("/{id}/notes/{noteId}")
    public NoteResponse updateNote(@PathVariable UUID id, @PathVariable UUID noteId, @Valid @RequestBody NoteRequest request) {
        return notes.update(CurrentUser.id(), id, noteId, request);
    }

    @DeleteMapping("/{id}/notes/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNote(@PathVariable UUID id, @PathVariable UUID noteId) {
        notes.delete(CurrentUser.id(), id, noteId);
    }
}
