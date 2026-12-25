package org.meisl.vereinsmelder.data.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.LineupApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LineupApplicationRepository extends JpaRepository<LineupApplication, UUID> {

    Optional<LineupApplication> findByCompetition_IdAndPlayer_Id(UUID competitionId, UUID playerId);

    @Query("select a from LineupApplication a join fetch a.player p join fetch p.club "
            + "where a.competition.id = :competitionId and p.active = true order by a.createdAt, p.lastname")
    List<LineupApplication> findWithPlayers(UUID competitionId);
}
