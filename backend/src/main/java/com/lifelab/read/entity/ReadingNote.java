package com.lifelab.read.entity;

import com.lifelab.common.entity.BaseEntity;
import com.lifelab.read.model.NoteType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "reading_notes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReadingNote extends BaseEntity {

    @Column(name = "book_id", nullable = false, updatable = false)
    private UUID bookId;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 5)
    private NoteType type;

    @Setter
    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Setter
    private Integer page;

    public ReadingNote(UUID bookId, UUID ownerId, NoteType type, String content, Integer page) {
        this.bookId = bookId;
        this.ownerId = ownerId;
        this.type = type;
        this.content = content;
        this.page = page;
    }
}
