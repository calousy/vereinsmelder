package org.meisl.vereinsmelder.data.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.LineupApplication;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Players apply for a place on their club's line-up card; the club decides. */
@Service
public class BewerbungService {

    public enum Stand { KEINE, BEWORBEN, AUFGESTELLT }

    public record Bewerbung(Player player, LocalDateTime createdAt, boolean linedUp) {
    }

    private final LineupApplicationRepository applications;
    private final CompetitionRepository competitions;
    private final TeamRepository teams;
    private final SpielerkontoService konten;
    private final Clock clock;

    public BewerbungService(LineupApplicationRepository applications, CompetitionRepository competitions,
                            TeamRepository teams, SpielerkontoService konten, Clock clock) {
        this.applications = applications;
        this.competitions = competitions;
        this.teams = teams;
        this.konten = konten;
        this.clock = clock;
    }

    public boolean istMoeglich(Competition competition) {
        return competition.getDate() == null || !LocalDate.now(clock).isAfter(competition.getDate());
    }

    public Stand stand(UUID competitionId, Player player) {
        if (aufgestellt(competitionId).contains(player)) {
            return Stand.AUFGESTELLT;
        }
        return applications.findByCompetition_IdAndPlayer_Id(competitionId, player.getId()).isPresent()
                ? Stand.BEWORBEN : Stand.KEINE;
    }

    @Transactional
    public void bewerben(UUID competitionId, User actor) {
        Player player = pruefen(competitionId, actor);
        if (stand(competitionId, player) != Stand.KEINE) {
            return;
        }
        LineupApplication application = new LineupApplication();
        application.setCompetition(competitions.getReferenceById(competitionId));
        application.setPlayer(player);
        application.setCreatedAt(LocalDateTime.now(clock));
        applications.save(application);
    }

    @Transactional
    public void zurueckziehen(UUID competitionId, User actor) {
        Player player = pruefen(competitionId, actor);
        if (stand(competitionId, player) == Stand.AUFGESTELLT) {
            throw new MeldungException("Sie sind schon aufgestellt. Bitte geben Sie Ihrem Verein Bescheid.");
        }
        applications.findByCompetition_IdAndPlayer_Id(competitionId, player.getId()).ifPresent(applications::delete);
    }

    /** What this user may see: the admin everything, managers their own club, anybody else nothing. */
    public List<Bewerbung> bewerbungen(UUID competitionId, User viewer) {
        if (viewer == null) {
            return List.of();
        }
        Set<Player> linedUp = aufgestellt(competitionId);
        return applications.findWithPlayers(competitionId).stream()
                .filter(a -> viewer.isAdmin() || viewer.isApprovedFor(a.getPlayer().getClub()))
                .map(a -> new Bewerbung(a.getPlayer(), a.getCreatedAt(), linedUp.contains(a.getPlayer()))).toList();
    }

    private Set<Player> aufgestellt(UUID competitionId) {
        return teams.findActiveWithPlayers(competitionId).stream()
                .flatMap(team -> team.getPlayers().stream()).collect(Collectors.toSet());
    }

    private Player pruefen(UUID competitionId, User actor) {
        Player player = konten.spieler(actor).orElseThrow(() ->
                new MeldungException("Ihr Spielerkonto ist noch nicht bestätigt."));
        if (!istMoeglich(competitions.findById(competitionId).orElseThrow())) {
            throw new MeldungException("Dieser Wettbewerb ist schon vorbei.");
        }
        return player;
    }
}
