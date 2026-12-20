package com.lifelab.read.service;

import com.lifelab.common.journey.MomentText;
import com.lifelab.common.search.SearchHit;
import com.lifelab.common.search.SearchKind;
import com.lifelab.common.search.SearchSource;
import com.lifelab.common.search.SearchTerms;
import com.lifelab.read.entity.Book;
import com.lifelab.read.model.NoteType;
import com.lifelab.read.repository.BookRepository;
import com.lifelab.read.repository.ReadingNoteRepository;
import com.lifelab.read.repository.SavedLinkRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** A reader's books, the notes and quotes taken in them, and their saved links. */
@Component
class ReadSearch implements SearchSource {

    private final BookRepository books;
    private final ReadingNoteRepository notes;
    private final SavedLinkRepository links;

    ReadSearch(BookRepository books, ReadingNoteRepository notes, SavedLinkRepository links) {
        this.books = books;
        this.notes = notes;
        this.links = links;
    }

    @Override
    public SearchKind.Module module() {
        return SearchKind.Module.READ;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SearchHit> search(UUID ownerId, SearchTerms terms, int limit) {
        var candidates = PageRequest.of(0, SearchTerms.CANDIDATES);
        List<SearchHit> hits = new ArrayList<>();

        books.searchOwn(ownerId, terms.pattern(), candidates).stream()
                .filter(b -> terms.matches(b.getTitle(), b.getAuthor(), b.getReview(), b.getCategory()))
                .limit(limit)
                .forEach(b -> hits.add(new SearchHit(SearchKind.BOOK, b.getId(), null, b.getTitle(),
                        terms.snippet(160, b.getAuthor(), b.getReview()), b.getUpdatedAt(), terms.matchesTitle(b.getTitle()))));

        var found = notes.searchOwn(ownerId, terms.pattern(), candidates).stream().filter(n -> terms.matches(n.getContent())).limit(limit).toList();
        Map<UUID, String> bookTitles = new HashMap<>();
        books.findAllById(found.stream().map(n -> n.getBookId()).collect(Collectors.toSet())).forEach((Book b) -> bookTitles.put(b.getId(), b.getTitle()));
        for (var n : found) {
            String book = bookTitles.getOrDefault(n.getBookId(), "a book");
            hits.add(new SearchHit(n.getType() == NoteType.QUOTE ? SearchKind.QUOTE : SearchKind.NOTE, n.getId(), n.getBookId(),
                    (n.getType() == NoteType.QUOTE ? "Quote from " : "Note on ") + book, terms.snippet(160, n.getContent()), n.getUpdatedAt(), false));
        }

        links.searchOwn(ownerId, terms.pattern(), candidates).stream()
                .filter(l -> terms.matches(l.getTitle(), l.getUrl(), l.getNote()))
                .limit(limit)
                .forEach(l -> hits.add(new SearchHit(SearchKind.LINK, l.getId(), null, MomentText.orElse(l.getTitle(), l.getUrl()),
                        terms.snippet(160, l.getNote(), l.getUrl()), l.getUpdatedAt(), terms.matchesTitle(l.getTitle()))));
        return hits;
    }
}
