package com.lifelab.read.repository;

import com.lifelab.read.entity.ReadingProgress;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReadingProgressRepository extends JpaRepository<ReadingProgress, UUID> {

    @Query("select coalesce(sum(p.delta), 0) from ReadingProgress p where p.ownerId = :owner and p.recordedAt >= :since")
    long pagesSince(@Param("owner") UUID owner, @Param("since") Instant since);
}
