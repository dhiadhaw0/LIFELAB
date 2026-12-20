package com.lifelab.storage.repository;

import com.lifelab.storage.entity.StoredFile;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoredFileRepository extends JpaRepository<StoredFile, UUID> {

    /** Ownership-scoped lookup: the only way mutating operations find a file. */
    Optional<StoredFile> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<StoredFile> findAllByOwnerId(UUID ownerId);
}
