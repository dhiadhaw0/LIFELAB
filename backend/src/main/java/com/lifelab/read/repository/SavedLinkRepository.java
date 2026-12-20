package com.lifelab.read.repository;

import com.lifelab.read.entity.SavedLink;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SavedLinkRepository extends JpaRepository<SavedLink, UUID>, JpaSpecificationExecutor<SavedLink> {

    Optional<SavedLink> findByIdAndOwnerId(UUID id, UUID ownerId);

    boolean existsByOwnerIdAndUrl(UUID ownerId, String url);

    long countByOwnerIdAndReadFalse(UUID ownerId);
}
