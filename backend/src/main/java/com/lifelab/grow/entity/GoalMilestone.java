package com.lifelab.grow.entity;

import com.lifelab.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "goal_milestones")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GoalMilestone extends BaseEntity {

    @Column(name = "goal_id", nullable = false, updatable = false)
    private UUID goalId;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false)
    private int position;

    @Setter
    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false)
    private boolean done;

    @Column(name = "done_at")
    private Instant doneAt;

    public GoalMilestone(UUID goalId, UUID ownerId, int position, String title) {
        this.goalId = goalId;
        this.ownerId = ownerId;
        this.position = position;
        this.title = title;
    }

    /** The timestamp and the flag always move together (a database CHECK says so too). */
    public void setDone(boolean done, Instant now) {
        if (done != this.done) {
            this.done = done;
            this.doneAt = done ? now : null;
        }
    }
}
