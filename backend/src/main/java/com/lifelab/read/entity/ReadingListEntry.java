package com.lifelab.read.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A book's place in a reading list. Gaps in {@code position} are fine: only the order matters. */
@Entity
@Table(name = "reading_list_books")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReadingListEntry {

    @EmbeddedId
    private ReadingListEntryId id;

    @Setter
    @Column(nullable = false)
    private int position;

    public ReadingListEntry(ReadingListEntryId id, int position) {
        this.id = id;
        this.position = position;
    }
}
