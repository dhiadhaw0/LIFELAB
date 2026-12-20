package com.lifelab.common.entity;

import com.lifelab.common.util.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Persistable;

/**
 * Application-generated UUIDv7 identity. Implements {@link Persistable} so Spring Data issues an
 * INSERT (not SELECT + merge) for entities whose id is assigned up-front.
 */
@MappedSuperclass
public abstract class AbstractIdEntity implements Persistable<UUID> {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id = UuidV7.generate();

    @Transient
    private boolean isNew = true;

    protected AbstractIdEntity() {
    }

    /** For entities whose id must be known before construction (e.g. to derive an object-store key). */
    protected AbstractIdEntity(UUID id) {
        this.id = id;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.isNew = false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) {
            return false;
        }
        return id.equals(((AbstractIdEntity) o).id);
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
