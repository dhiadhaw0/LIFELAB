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
@Table(name = "weekly_objectives")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WeeklyObjective extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    /** The Monday of the week. */
    @Setter
    @Column(name = "week_start", nullable = false)
    private LocalDate weekStart;

    @Setter
    @Column(nullable = false, length = 200)
    private String title;

    @Setter
    @Column(nullable = false)
    private boolean done;

    @Setter
    @Column(name = "goal_id")
    private UUID goalId;

    public WeeklyObjective(UUID ownerId, LocalDate weekStart, String title) {
        this.ownerId = ownerId;
        this.weekStart = weekStart;
        this.title = title;
    }
}
