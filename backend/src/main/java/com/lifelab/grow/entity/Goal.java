package com.lifelab.grow.entity;

import com.lifelab.common.entity.BaseEntity;
import com.lifelab.grow.model.GoalStatus;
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
@Table(name = "goals")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Goal extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Column(nullable = false, length = 200)
    private String title;

    @Setter
    @Column(columnDefinition = "text")
    private String description;

    @Setter
    @Column(length = 60)
    private String category;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private GoalStatus status = GoalStatus.ACTIVE;

    @Setter
    @Column(name = "target_date")
    private LocalDate targetDate;

    /** Only meaningful while the goal has no milestones; otherwise the milestones decide. */
    @Setter
    @Column(name = "progress_percent", nullable = false)
    private short progressPercent;

    @Setter
    @Column(name = "achieved_on")
    private LocalDate achievedOn;

    @Version
    private long version;

    public Goal(UUID ownerId, String title) {
        this.ownerId = ownerId;
        this.title = title;
    }
}
