package org.meisl.vereinsmelder.data.service;

import java.util.List;
import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TeamRepository extends JpaRepository<Team, UUID> {

    @Query("select distinct t from Team t left join fetch t.players "
            + "where t.competition.id = :competitionId and t.enabled = true order by t.registered, t.name")
    List<Team> findActiveWithPlayers(UUID competitionId);
}
