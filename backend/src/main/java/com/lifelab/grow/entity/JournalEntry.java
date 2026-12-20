package com.lifelab.grow.entity;

import com.lifelab.common.entity.BaseEntity;
import com.lifelab.grow.model.JournalKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "journal_entries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JournalEntry extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 11)
    private JournalKind kind;

    @Setter
    @Column(length = 200)
    private String title;

    @Setter
    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Setter
    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    /** Time spent, for a self-development activity only. */
    @Setter
    private Short minutes;

    @Version
    private long version;

    public JournalEntry(UUID ownerId, JournalKind kind, String content, LocalDate entryDate) {
        this.ownerId = ownerId;
        this.kind = kind;
        this.content = content;
        this.entryDate = entryDate;
    }
}
