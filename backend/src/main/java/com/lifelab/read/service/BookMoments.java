package com.lifelab.read.service;

import com.lifelab.common.journey.Moment;
import com.lifelab.common.journey.MomentKind;
import com.lifelab.common.journey.MomentSource;
import com.lifelab.common.journey.MomentText;
import com.lifelab.read.repository.BookRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** A finished book is a milestone, dated by the day it was finished. */
@Component
class BookMoments implements MomentSource {

    private final BookRepository books;

    BookMoments(BookRepository books) {
        this.books = books;
    }

    @Override
    public MomentKind kind() {
        return MomentKind.BOOK_FINISHED;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Moment> latest(UUID ownerId, LocalDate from, LocalDate to, int limit) {
        return books.finishedBetween(ownerId, from, to, PageRequest.of(0, limit)).stream()
                .map(b -> new Moment(kind(), b.getId(), b.getFinishedOn(), b.getTitle(),
                        MomentText.snippet(b.getAuthor() == null ? null : "by " + b.getAuthor(), 200)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long count(UUID ownerId, LocalDate from, LocalDate to) {
        return books.countFinishedBetween(ownerId, from, to);
    }
}
