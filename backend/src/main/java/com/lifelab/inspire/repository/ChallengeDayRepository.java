package com.lifelab.inspire.repository;

import com.lifelab.inspire.entity.ChallengeDay;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChallengeDayRepository extends JpaRepository<ChallengeDay, UUID> {

    List<ChallengeDay> findByChallengeIdOrderByDayNumber(UUID challengeId);

    Optional<ChallengeDay> findByChallengeIdAndDayNumber(UUID challengeId, short dayNumber);

    long countByChallengeId(UUID challengeId);

    long countByOwnerId(UUID ownerId);

    @Query("select d.challengeId as challengeId, count(d) as done from ChallengeDay d where d.challengeId in :ids group by d.challengeId")
    List<DoneCount> doneCounts(@Param("ids") Collection<UUID> ids);

    interface DoneCount {
        UUID getChallengeId();

        long getDone();
    }
}
