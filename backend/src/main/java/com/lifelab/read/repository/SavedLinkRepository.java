package com.lifelab.read.repository;

import java.util.List;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;
import com.lifelab.read.entity.SavedLink;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SavedLinkRepository extends JpaRepository<SavedLink, UUID>, JpaSpecificationExecutor<SavedLink> {

    Optional<SavedLink> findByIdAndOwnerId(UUID id, UUID ownerId);

    boolean existsByOwnerIdAndUrl(UUID ownerId, String url);

    long countByOwnerIdAndReadFalse(UUID ownerId);

    @Query("""
            select l from SavedLink l
             where l.ownerId = :owner and (
                   lower(l.title) like :pattern escape '\\' or
                   lower(l.url) like :pattern escape '\\' or
                   lower(l.note) like :pattern escape '\\')
             order by l.updatedAt desc, l.id desc
            """)
    List<SavedLink> searchOwn(@Param("owner") UUID owner, @Param("pattern") String pattern, Pageable pageable);
}
