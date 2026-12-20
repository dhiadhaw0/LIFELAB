package com.lifelab.inspire.entity;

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

/** One day of a challenge that was done. Days not done have no row. */
@Entity
@Table(name = "challenge_days")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChallengeDay extends BaseEntity {

    @Column(name = "challenge_id", nullable = false, updatable = false)
    private UUID challengeId;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "day_number", nullable = false, updatable = false)
    private short dayNumber;

    @Setter
    @Column(name = "done_on", nullable = false)
    private LocalDate doneOn;

    @Setter
    @Column(length = 500)
    private String note;

    public ChallengeDay(UUID challengeId, UUID ownerId, int dayNumber, LocalDate doneOn, String note) {
        this.challengeId = challengeId;
        this.ownerId = ownerId;
        this.dayNumber = (short) dayNumber;
        this.doneOn = doneOn;
        this.note = note;
    }
}
