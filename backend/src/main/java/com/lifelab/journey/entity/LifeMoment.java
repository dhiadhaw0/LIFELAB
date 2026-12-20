package com.lifelab.journey.entity;

import com.lifelab.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Something a person chose to put on their own timeline: a move, a new job, a wedding, a decision. Private to its owner. */
@Entity
@Table(name = "life_moments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LifeMoment extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Column(nullable = false, length = 200)
    private String title;

    @Setter
    @Column(length = 2000)
    private String note;

    @Setter
    @Column(name = "moment_date", nullable = false)
    private LocalDate momentDate;

    @Version
    private long version;

    public LifeMoment(UUID ownerId, String title, LocalDate momentDate) {
        this.ownerId = ownerId;
        this.title = title;
        this.momentDate = momentDate;
    }
}
