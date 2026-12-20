package com.lifelab.grow.entity;

import com.lifelab.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "mood_entries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MoodEntry extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "entry_date", nullable = false, updatable = false)
    private LocalDate entryDate;

    @Setter
    @Column(nullable = false)
    private short mood;

    @Setter
    private Short energy;

    @Setter
    @Column(length = 2000)
    private String note;

    public MoodEntry(UUID ownerId, LocalDate entryDate, short mood) {
        this.ownerId = ownerId;
        this.entryDate = entryDate;
        this.mood = mood;
    }
}
