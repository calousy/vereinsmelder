package org.meisl.vereinsmelder.data.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.RegistrationEvent;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The line-up card (Startkarte) of a team. */
@Service
public class LineupService {

    public static final int MAX_PLAYERS = 5;

    private final TeamRepository teams;
    private final PlayerRepository players;
    private final HistoryService history;
    private final Clock clock;

    public LineupService(TeamRepository teams, PlayerRepository players, HistoryService history, Clock clock) {
        this.teams = teams;
        this.players = players;
        this.history = history;
        this.clock = clock;
    }

    /** Active teams in order of registration, with their players. */
    public List<Team> teams(UUID competitionId) {
        return teams.findActiveWithPlayers(competitionId);
    }

    public boolean kannSehen(Team team, User viewer) {
        return viewer != null && (viewer.isAdmin() || viewer.isApprovedFor(team.getClub()));
    }

    public boolean kannBearbeiten(Team team, User actor) {
        if (actor == null || !team.isEnabled()) {
            return false;
        }
        LocalDate day = team.getCompetition().getDate();
        return actor.isAdmin()
                || actor.isApprovedFor(team.getClub()) && (day == null || !LocalDate.now(clock).isAfter(day));
    }

    @Transactional
    public void speichern(UUID teamId, Set<UUID> playerIds, User actor) {
        Team team = teams.findById(teamId).orElseThrow();
        if (!kannBearbeiten(team, actor)) {
            throw new MeldungException("Diese Startkarte kann nicht mehr geändert werden.");
        }
        if (zuweisen(team, playerIds)) {
            history.record(RegistrationEvent.Type.LINEUP_CHANGED, team, actor);
        }
    }

    /** Returns whether the card changed. Players already on the card may stay, even if they left the club since. */
    boolean zuweisen(Team team, Set<UUID> playerIds) {
        if (playerIds.size() > MAX_PLAYERS) {
            throw new MeldungException("Auf eine Startkarte passen höchstens " + MAX_PLAYERS + " Spieler.");
        }
        Set<Player> selected = new HashSet<>(players.findAllById(playerIds));
        boolean valid = selected.size() == playerIds.size() && selected.stream().allMatch(p ->
                team.getPlayers().contains(p) || p.isActive() && p.getClub().equals(team.getClub()));
        if (!valid) {
            throw new MeldungException("Ein ausgewählter Spieler gehört nicht (mehr) zu diesem Verein.");
        }
        if (team.getPlayers().equals(selected)) {
            return false;
        }
        team.setPlayers(selected);
        teams.save(team);
        return true;
    }
}
