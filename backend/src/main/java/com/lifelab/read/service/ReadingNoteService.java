package com.lifelab.read.service;

import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.read.dto.NoteRequest;
import com.lifelab.read.dto.NoteResponse;
import com.lifelab.read.entity.Book;
import com.lifelab.read.entity.ReadingNote;
import com.lifelab.read.mapper.ReadMapper;
import com.lifelab.read.model.NoteType;
import com.lifelab.read.repository.BookRepository;
import com.lifelab.read.repository.ReadingNoteRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Notes and quotations belong to a book, which belongs to a user: both are checked on every call. */
@Service
public class ReadingNoteService {

    private final ReadingNoteRepository notes;
    private final BookRepository books;
    private final ReadMapper mapper;

    public ReadingNoteService(ReadingNoteRepository notes, BookRepository books, ReadMapper mapper) {
        this.notes = notes;
        this.books = books;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> list(UUID ownerId, UUID bookId, NoteType type) {
        requireBook(ownerId, bookId);
        var found = type == null
                ? notes.findAllByBookIdAndOwnerIdOrderByCreatedAtDesc(bookId, ownerId)
                : notes.findAllByBookIdAndOwnerIdAndTypeOrderByCreatedAtDesc(bookId, ownerId, type);
        return found.stream().map(mapper::toResponse).toList();
    }

    @Transactional
    public NoteResponse create(UUID ownerId, UUID bookId, NoteRequest r) {
        Book book = requireBook(ownerId, bookId);
        checkPage(book, r.page());
        ReadingNote note = new ReadingNote(bookId, ownerId, r.type(), clean(r.content()), r.page());
        return mapper.toResponse(notes.saveAndFlush(note));
    }

    @Transactional
    public NoteResponse update(UUID ownerId, UUID bookId, UUID noteId, NoteRequest r) {
        Book book = requireBook(ownerId, bookId);
        ReadingNote note = notes.findByIdAndBookIdAndOwnerId(noteId, bookId, ownerId)
                .orElseThrow(() -> ResourceNotFoundException.of("Note"));
        checkPage(book, r.page());
        note.setType(r.type());
        note.setContent(clean(r.content()));
        note.setPage(r.page());
        return mapper.toResponse(notes.saveAndFlush(note));
    }

    @Transactional
    public void delete(UUID ownerId, UUID bookId, UUID noteId) {
        requireBook(ownerId, bookId);
        ReadingNote note = notes.findByIdAndBookIdAndOwnerId(noteId, bookId, ownerId)
                .orElseThrow(() -> ResourceNotFoundException.of("Note"));
        notes.delete(note);
    }

    private Book requireBook(UUID ownerId, UUID bookId) {
        return books.findByIdAndOwnerId(bookId, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Book"));
    }

    private static void checkPage(Book book, Integer page) {
        if (page != null && book.getTotalPages() != null && page > book.getTotalPages()) {
            throw new BusinessRuleException("That page is beyond the last page (" + book.getTotalPages() + ")");
        }
    }

    private static String clean(String s) {
        return s.replace("\u0000", "").strip();
    }
}
