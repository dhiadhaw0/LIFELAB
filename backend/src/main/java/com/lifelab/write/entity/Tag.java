package com.lifelab.write.entity;

import com.lifelab.common.entity.AbstractIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Rows are created through {@code TagRepository.insertIfAbsent} (race-free), never by saving this entity. */
@Entity
@Table(name = "tags")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Tag extends AbstractIdEntity {

    @Column(nullable = false, updatable = false, length = 30)
    private String name;
}
