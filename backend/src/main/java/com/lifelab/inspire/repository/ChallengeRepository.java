package com.lifelab.inspire.repository;

import com.lifelab.inspire.entity.Challenge;
import com.lifelab.inspire.model.ChallengeStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChallengeRepository extends JpaRepository<Challenge, UUID> {

    Optional<Challenge> findByIdAndOwnerId(UUID id, UUID ownerId);

    Page<Challenge> findByOwnerId(UUID ownerId, Pageable pageable);

    Page<Challenge> findByOwnerIdAndStatus(UUID ownerId, ChallengeStatus status, Pageable pageable);

    long countByOwnerId(UUID ownerId);

    long countByOwnerIdAndStatus(UUID ownerId, ChallengeStatus status);

    @Query("""
            select c from Challenge c
             where c.ownerId = :owner and (
                   lower(c.title) like :pattern escape '\\' or
                   lower(c.description) like :pattern escape '\\')
             order by c.updatedAt desc, c.id desc
            """)
    List<Challenge> searchOwn(@Param("owner") UUID owner, @Param("pattern") String pattern, Pageable pageable);
}
