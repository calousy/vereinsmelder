package org.meisl.vereinsmelder.data.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.meisl.vereinsmelder.data.entity.Club;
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

    /** Row 1 is the captain, row 2 the substitute captain. */
    public static final int ROWS = 6;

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

    /** What a club is registered for; competitions without a date count as upcoming. */
    public record ClubTeams(List<Team> upcoming, List<Team> past) {
    }

    /** Upcoming competitions start with the next one, past ones with the latest. */
    public ClubTeams vereinsTeams(Club club, User viewer) {
        if (viewer == null || !viewer.isAdmin() && !viewer.isApprovedFor(club)) {
            throw new MeldungException("Sie haben keinen Zugriff auf die Meldungen dieses Vereins.");
        }
        LocalDate today = LocalDate.now(clock);
        Comparator<Team> byDate = Comparator.comparing(team -> team.getCompetition().getDate(),
                Comparator.nullsLast(Comparator.naturalOrder()));
        Map<Boolean, List<Team>> byPast = teams.findActiveByClubWithPlayers(club.getId()).stream()
                .sorted(Comparator.comparing(Team::getName)).collect(Collectors.partitioningBy(team ->
                        team.getCompetition().getDate() != null && team.getCompetition().getDate().isBefore(today)));
        return new ClubTeams(byPast.get(false).stream().sorted(byDate).toList(),
                byPast.get(true).stream().sorted(byDate.reversed()).toList());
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
    public void speichern(UUID teamId, Map<Integer, UUID> playerIds, User actor) {
        Team team = teams.findById(teamId).orElseThrow();
        if (!kannBearbeiten(team, actor)) {
            throw new MeldungException("Diese Startkarte kann nicht mehr geändert werden.");
        }
        if (zuweisen(team, playerIds)) {
            history.record(RegistrationEvent.Type.LINEUP_CHANGED, team, actor);
        }
    }

    /** Returns whether the card changed. Players already on the card may stay, even if they left the club since. */
    boolean zuweisen(Team team, Map<Integer, UUID> playerIds) {
        if (playerIds.keySet().stream().anyMatch(row -> row < 1 || row > ROWS)) {
            throw new MeldungException("Auf eine Startkarte passen höchstens " + ROWS + " Spieler.");
        }
        Map<UUID, Player> found = players.findAllById(playerIds.values()).stream()
                .collect(Collectors.toMap(Player::getId, Function.identity()));
        if (new HashSet<>(playerIds.values()).size() < playerIds.size()) {
            throw new MeldungException("Ein Spieler steht mehrfach auf der Startkarte.");
        }
        boolean valid = found.size() == playerIds.size() && found.values().stream().allMatch(p ->
                team.getPlayers().contains(p) || p.isActive() && p.getClub().equals(team.getClub()));
        if (!valid) {
            throw new MeldungException("Ein ausgewählter Spieler gehört nicht (mehr) zu diesem Verein.");
        }
        Map<Integer, Player> selected = new HashMap<>();
        playerIds.forEach((row, id) -> selected.put(row, found.get(id)));
        if (team.getLineup().equals(selected)) {
            return false;
        }
        team.setLineup(selected);
        teams.save(team);
        return true;
    }
}
