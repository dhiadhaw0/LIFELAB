package com.lifelab.create.entity;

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
@Table(name = "project_steps")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProjectStep extends BaseEntity {

    @Column(name = "project_id", nullable = false, updatable = false)
    private UUID projectId;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Column(nullable = false)
    private int position;

    @Setter
    @Column(nullable = false, length = 200)
    private String title;

    @Setter
    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false)
    private boolean done;

    @Column(name = "done_at")
    private Instant doneAt;

    public ProjectStep(UUID projectId, UUID ownerId, int position, String title, String description) {
        this.projectId = projectId;
        this.ownerId = ownerId;
        this.position = position;
        this.title = title;
        this.description = description;
    }

    /** {@code done} and {@code doneAt} move together (also enforced by a CHECK constraint). */
    public void setDone(boolean done, Instant now) {
        if (done == this.done) {
            return;
        }
        this.done = done;
        this.doneAt = done ? now : null;
    }
}
