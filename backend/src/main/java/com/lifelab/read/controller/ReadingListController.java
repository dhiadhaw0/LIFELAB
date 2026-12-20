package com.lifelab.read.controller;

import com.lifelab.read.dto.BookIdRequest;
import com.lifelab.read.dto.BookOrderRequest;
import com.lifelab.read.dto.ListRequest;
import com.lifelab.read.dto.ReadingListDetail;
import com.lifelab.read.dto.ReadingListSummary;
import com.lifelab.read.service.ReadingListService;
import com.lifelab.security.CurrentUser;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Named, ordered collections of the user's own books. */
@RestController
@RequestMapping("/api/v1/reading-lists")
@Tag(name = "Read")
public class ReadingListController {

    private final ReadingListService lists;

    public ReadingListController(ReadingListService lists) {
        this.lists = lists;
    }

    @GetMapping
    public List<ReadingListSummary> list() {
        return lists.list(CurrentUser.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReadingListDetail create(@Valid @RequestBody ListRequest request) {
        return lists.create(CurrentUser.id(), request);
    }

    @GetMapping("/{id}")
    public ReadingListDetail get(@PathVariable UUID id) {
        return lists.get(CurrentUser.id(), id);
    }

    @PutMapping("/{id}")
    public ReadingListDetail update(@PathVariable UUID id, @Valid @RequestBody ListRequest request) {
        return lists.update(CurrentUser.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        lists.delete(CurrentUser.id(), id);
    }

    @PostMapping("/{id}/books")
    public ReadingListDetail addBook(@PathVariable UUID id, @Valid @RequestBody BookIdRequest request) {
        return lists.addBook(CurrentUser.id(), id, request.bookId());
    }

    @DeleteMapping("/{id}/books/{bookId}")
    public ReadingListDetail removeBook(@PathVariable UUID id, @PathVariable UUID bookId) {
        return lists.removeBook(CurrentUser.id(), id, bookId);
    }

    @PutMapping("/{id}/books/order")
    public ReadingListDetail reorder(@PathVariable UUID id, @Valid @RequestBody BookOrderRequest request) {
        return lists.reorder(CurrentUser.id(), id, request.bookIds());
    }
}
