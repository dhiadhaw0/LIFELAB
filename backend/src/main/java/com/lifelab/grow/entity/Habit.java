package com.lifelab.grow.entity;

import com.lifelab.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "habits")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Habit extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Column(nullable = false, length = 120)
    private String name;

    @Setter
    @Column(length = 500)
    private String description;

    /** How many days a week the habit is aimed at, 1 to 7. */
    @Setter
    @Column(name = "target_per_week", nullable = false)
    private short targetPerWeek = 7;

    @Setter
    @Column(nullable = false)
    private boolean archived;

    @Version
    private long version;

    public Habit(UUID ownerId, String name) {
        this.ownerId = ownerId;
        this.name = name;
    }
}
