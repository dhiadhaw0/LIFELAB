package com.lifelab.read.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.read.dto.BookSummary;
import com.lifelab.read.dto.ListRequest;
import com.lifelab.read.dto.ReadingListDetail;
import com.lifelab.read.dto.ReadingListSummary;
import com.lifelab.read.entity.Book;
import com.lifelab.read.entity.ReadingList;
import com.lifelab.read.entity.ReadingListEntry;
import com.lifelab.read.entity.ReadingListEntryId;
import com.lifelab.read.mapper.ReadMapper;
import com.lifelab.read.repository.BookRepository;
import com.lifelab.read.repository.ReadingListEntryRepository;
import com.lifelab.read.repository.ReadingListRepository;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Named, ordered collections of the user's own books. */
@Service
public class ReadingListService {

    static final int MAX_BOOKS_PER_LIST = 200;

    private final ReadingListRepository lists;
    private final ReadingListEntryRepository entries;
    private final BookRepository books;
    private final ReadMapper mapper;

    public ReadingListService(ReadingListRepository lists, ReadingListEntryRepository entries, BookRepository books, ReadMapper mapper) {
        this.lists = lists;
        this.entries = entries;
        this.books = books;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ReadingListSummary> list(UUID ownerId) {
        List<ReadingList> all = lists.findAllByOwnerIdOrderByUpdatedAtDesc(ownerId);
        Map<UUID, Long> counts = new HashMap<>();
        if (!all.isEmpty()) {
            entries.countsFor(all.stream().map(ReadingList::getId).toList()).forEach(c -> counts.put(c.getListId(), c.getCount()));
        }
        return all.stream().map(l -> summary(l, counts.getOrDefault(l.getId(), 0L))).toList();
    }

    @Transactional(readOnly = true)
    public ReadingListDetail get(UUID ownerId, UUID id) {
        return detail(owned(ownerId, id));
    }

    @Transactional
    public ReadingListDetail create(UUID ownerId, ListRequest r) {
        String name = r.name().strip();
        if (lists.existsByOwnerIdAndNameIgnoreCase(ownerId, name)) {
            throw new ConflictException("You already have a list with that name");
        }
        ReadingList list = new ReadingList(ownerId, name);
        list.setDescription(blankToNull(r.description()));
        return detail(lists.saveAndFlush(list));
    }

    @Transactional
    public ReadingListDetail update(UUID ownerId, UUID id, ListRequest r) {
        ReadingList list = owned(ownerId, id);
        String name = r.name().strip();
        if (lists.existsByOwnerIdAndNameIgnoreCaseAndIdNot(ownerId, name, id)) {
            throw new ConflictException("You already have a list with that name");
        }
        list.setName(name);
        list.setDescription(blankToNull(r.description()));
        return detail(lists.saveAndFlush(list));
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        lists.delete(owned(ownerId, id)); // entries go with it (ON DELETE CASCADE); the books stay
    }

    @Transactional
    public ReadingListDetail addBook(UUID ownerId, UUID listId, UUID bookId) {
        ReadingList list = owned(ownerId, listId);
        Book book = books.findByIdAndOwnerId(bookId, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Book"));
        ReadingListEntryId key = new ReadingListEntryId(listId, book.getId());
        if (!entries.existsById(key)) {
            if (entries.countsFor(List.of(listId)).stream().mapToLong(ReadingListEntryRepository.ListCount::getCount).sum() >= MAX_BOOKS_PER_LIST) {
                throw new BusinessRuleException("A list can hold up to " + MAX_BOOKS_PER_LIST + " books");
            }
            entries.saveAndFlush(new ReadingListEntry(key, entries.maxPosition(listId) + 1));
        }
        return detail(list);
    }

    @Transactional
    public ReadingListDetail removeBook(UUID ownerId, UUID listId, UUID bookId) {
        ReadingList list = owned(ownerId, listId);
        ReadingListEntryId key = new ReadingListEntryId(listId, bookId);
        if (entries.existsById(key)) {
            entries.deleteById(key);
            entries.flush();
        }
        return detail(list);
    }

    @Transactional
    public ReadingListDetail reorder(UUID ownerId, UUID listId, List<UUID> orderedBookIds) {
        ReadingList list = owned(ownerId, listId);
        List<ReadingListEntry> current = entries.findAllInOrder(listId);
        Set<UUID> expected = current.stream().map(e -> e.getId().getBookId()).collect(Collectors.toSet());
        if (orderedBookIds.size() != expected.size() || !new HashSet<>(orderedBookIds).equals(expected)) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "The order must list exactly the books that are in the list");
        }
        Map<UUID, ReadingListEntry> byBook = current.stream().collect(Collectors.toMap(e -> e.getId().getBookId(), Function.identity()));
        for (int i = 0; i < orderedBookIds.size(); i++) {
            byBook.get(orderedBookIds.get(i)).setPosition(i);
        }
        entries.flush();
        return detail(list);
    }

    // ---- helpers ----

    private ReadingList owned(UUID ownerId, UUID id) {
        return lists.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Reading list"));
    }

    private ReadingListDetail detail(ReadingList list) {
        List<ReadingListEntry> ordered = entries.findAllInOrder(list.getId());
        Map<UUID, Book> byId = books.findAllById(ordered.stream().map(e -> e.getId().getBookId()).toList()).stream()
                .collect(Collectors.toMap(Book::getId, Function.identity()));
        List<BookSummary> summaries = ordered.stream()
                .map(e -> byId.get(e.getId().getBookId()))
                .filter(b -> b != null && b.getOwnerId().equals(list.getOwnerId()))
                .map(mapper::toSummary)
                .toList();
        return new ReadingListDetail(list.getId(), list.getName(), list.getDescription(), summaries.size(), summaries,
                list.getCreatedAt(), list.getUpdatedAt());
    }

    private static ReadingListSummary summary(ReadingList l, long count) {
        return new ReadingListSummary(l.getId(), l.getName(), l.getDescription(), count, l.getCreatedAt(), l.getUpdatedAt());
    }

    private static String blankToNull(String s) {
        String c = s == null ? "" : s.replace("\u0000", "").strip();
        return c.isEmpty() ? null : c;
    }
}
