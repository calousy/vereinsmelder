package org.meisl.vereinsmelder.data.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.RegistrationEvent;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.mail.RegistrationMail;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registers teams for a competition and withdraws them. */
@Service
public class MelderService {

    private final TeamRepository teams;
    private final CompetitionRepository competitions;
    private final ClubRepository clubs;
    private final LineupService lineups;
    private final HistoryService history;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public MelderService(TeamRepository teams, CompetitionRepository competitions, ClubRepository clubs,
                         LineupService lineups, HistoryService history, ApplicationEventPublisher events, Clock clock) {
        this.events = events;
        this.teams = teams;
        this.competitions = competitions;
        this.clubs = clubs;
        this.lineups = lineups;
        this.history = history;
        this.clock = clock;
    }

    /** Without a deadline, registration is open until the end of the competition day. */
    public boolean istOffen(Competition competition) {
        LocalDateTime end = competition.getRegistrationEnd();
        if (end == null) {
            if (competition.getDate() == null) {
                return true;
            }
            end = competition.getDate().plusDays(1).atStartOfDay();
        }
        return LocalDateTime.now(clock).isBefore(end);
    }

    public boolean kannMelden(Competition competition, Club club, User actor) {
        return actor != null && (actor.isAdmin() || actor.isApprovedFor(club) && istOffen(competition));
    }

    @Transactional
    public Team melden(UUID competitionId, UUID clubId, Map<Integer, UUID> playerIds, User actor) {
        Competition competition = competitions.findById(competitionId).orElseThrow();
        Club club = clubs.findById(clubId).orElseThrow();
        pruefen(competition, club, actor);

        Team team = new Team();
        team.setCompetition(competition);
        team.setClub(club);
        team.setName(freierName(competition, club));
        LocalDateTime now = LocalDateTime.now(clock);
        team.setRegistered(now);
        team.setUpdated(now);
        team = teams.save(team);
        lineups.zuweisen(team, playerIds);
        bestaetigen(history.record(RegistrationEvent.Type.REGISTERED, team, actor), competition);
        return team;
    }

    @Transactional
    public void abmelden(UUID teamId, User actor) {
        Team team = teams.findById(teamId).orElseThrow();
        pruefen(team.getCompetition(), team.getClub(), actor);
        if (!team.isEnabled()) {
            throw new MeldungException("Diese Mannschaft ist bereits abgemeldet.");
        }
        team.setEnabled(false);
        team.setUpdated(LocalDateTime.now(clock));
        teams.save(team);
        bestaetigen(history.record(RegistrationEvent.Type.WITHDRAWN, team, actor), team.getCompetition());
    }

    /** The mail goes out once this transaction is through. */
    private void bestaetigen(RegistrationEvent event, Competition competition) {
        events.publishEvent(new RegistrationMail(event.getType() == RegistrationEvent.Type.REGISTERED,
                event.getClubId(), event.getTeamName(), competition.getId(), competition.getName(),
                competition.getDate(),
                competition.getVenue() == null ? null : competition.getVenue().getDescription(),
                competition.getRegistrationEnd(), event.getHappenedAt(),
                event.getActorName(), event.isByAdmin()));
    }

    private void pruefen(Competition competition, Club club, User actor) {
        if (kannMelden(competition, club, actor)) {
            return;
        }
        throw new MeldungException(actor != null && actor.isApprovedFor(club)
                ? "Die Meldefrist ist abgelaufen. Bitte wenden Sie sich an den Administrator."
                : "Sie dürfen für diesen Verein nicht melden.");
    }

    /** "SV Mehring", "SV Mehring 2", ...: the first name no active team has. */
    private String freierName(Competition competition, Club club) {
        Set<String> taken = teams.findActiveWithPlayers(competition.getId()).stream()
                .filter(t -> club.equals(t.getClub())).map(Team::getName).collect(Collectors.toSet());
        String name = club.getName();
        for (int number = 2; taken.contains(name); number++) {
            name = club.getName() + " " + number;
        }
        return name;
    }
}
