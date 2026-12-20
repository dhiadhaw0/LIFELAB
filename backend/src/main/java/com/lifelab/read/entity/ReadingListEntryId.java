package com.lifelab.read.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReadingListEntryId implements Serializable {

    @Column(name = "list_id", nullable = false)
    private UUID listId;

    @Column(name = "book_id", nullable = false)
    private UUID bookId;

    public ReadingListEntryId(UUID listId, UUID bookId) {
        this.listId = listId;
        this.bookId = bookId;
    }
}
