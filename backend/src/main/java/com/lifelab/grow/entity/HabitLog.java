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

@Entity
@Table(name = "habit_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HabitLog extends BaseEntity {

    @Column(name = "habit_id", nullable = false, updatable = false)
    private UUID habitId;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "log_date", nullable = false, updatable = false)
    private LocalDate logDate;

    public HabitLog(UUID habitId, UUID ownerId, LocalDate logDate) {
        this.habitId = habitId;
        this.ownerId = ownerId;
        this.logDate = logDate;
    }
}
