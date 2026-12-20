package com.lifelab.inspire.repository;

import com.lifelab.inspire.entity.Idea;
import com.lifelab.inspire.model.IdeaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IdeaRepository extends JpaRepository<Idea, UUID>, JpaSpecificationExecutor<Idea> {

    Optional<Idea> findByIdAndOwnerId(UUID id, UUID ownerId);

    long countByOwnerId(UUID ownerId);

    long countByOwnerIdAndStatus(UUID ownerId, IdeaStatus status);

    @Query("""
            select i from Idea i
             where i.ownerId = :owner and (
                   lower(i.title) like :pattern escape '\\' or
                   lower(i.note) like :pattern escape '\\')
             order by i.updatedAt desc, i.id desc
            """)
    List<Idea> searchOwn(@Param("owner") UUID owner, @Param("pattern") String pattern, Pageable pageable);
}
