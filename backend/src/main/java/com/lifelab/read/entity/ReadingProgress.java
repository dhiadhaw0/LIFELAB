package com.lifelab.read.entity;

import com.lifelab.common.entity.AbstractIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One row per change of the current page; {@code delta} may be negative when a page number is corrected. */
@Entity
@Table(name = "reading_progress")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReadingProgress extends AbstractIdEntity {

    @Column(name = "book_id", nullable = false, updatable = false)
    private UUID bookId;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false, updatable = false)
    private int page;

    @Column(nullable = false, updatable = false)
    private int delta;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    public ReadingProgress(UUID bookId, UUID ownerId, int page, int delta, Instant recordedAt) {
        this.bookId = bookId;
        this.ownerId = ownerId;
        this.page = page;
        this.delta = delta;
        this.recordedAt = recordedAt;
    }
}
