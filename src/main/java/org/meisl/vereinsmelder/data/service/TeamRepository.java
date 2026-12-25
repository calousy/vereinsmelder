package org.meisl.vereinsmelder.data.service;

import java.util.List;
import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TeamRepository extends JpaRepository<Team, UUID> {

    @Query("select distinct t from Team t left join fetch t.lineup "
            + "where t.competition.id = :competitionId and t.enabled = true order by t.registered, t.name")
    List<Team> findActiveWithPlayers(UUID competitionId);

    @Query("select distinct t from Team t left join fetch t.lineup join fetch t.competition "
            + "where t.club.id = :clubId and t.enabled = true")
    List<Team> findActiveByClubWithPlayers(UUID clubId);
}
