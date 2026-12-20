package com.lifelab.read.entity;

import com.lifelab.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "reading_lists")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReadingList extends BaseEntity {

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Setter
    @Column(nullable = false, length = 100)
    private String name;

    @Setter
    @Column(length = 500)
    private String description;

    public ReadingList(UUID ownerId, String name) {
        this.ownerId = ownerId;
        this.name = name;
    }
}
