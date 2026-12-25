package org.meisl.vereinsmelder.data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.ClubRepository;
import org.meisl.vereinsmelder.data.service.CompetitionRepository;
import org.meisl.vereinsmelder.data.service.PlayerRepository;
import org.meisl.vereinsmelder.data.service.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Starts the app against H2 with all migrations and offers test data. Names are unique, tests do not clean up. */
@SpringBootTest
@ActiveProfiles("test")
public abstract class DataTest {

    protected static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    @Autowired
    protected ClubRepository clubs;
    @Autowired
    protected CompetitionRepository competitions;
    @Autowired
    protected UserRepository users;
    @Autowired
    protected PlayerRepository players;

    protected Club club(String prefix) {
        Club club = new Club();
        club.setName(prefix + " " + UUID.randomUUID());
        return clubs.save(club);
    }

    protected Competition competition(LocalDate date, LocalDateTime registrationEnd) {
        Competition competition = new Competition();
        competition.setName("Kreispokal");
        competition.setDate(date);
        competition.setRegistrationEnd(registrationEnd);
        return competitions.save(competition);
    }

    protected Competition openCompetition() {
        return competition(LocalDate.now(BERLIN).plusDays(10), LocalDateTime.now(BERLIN).plusDays(5));
    }

    protected Competition closedCompetition() {
        return competition(LocalDate.now(BERLIN).plusDays(1), LocalDateTime.now(BERLIN).minusMinutes(1));
    }

    protected User user(Club club, Role... roles) {
        User user = new User();
        user.setUsername(UUID.randomUUID().toString());
        user.setFirstname("Hans");
        user.setLastname("Huber");
        user.setManagerOf(club);
        user.setRoles(new HashSet<>(Set.of(roles)));
        return users.save(user);
    }

    /** The given players in rows 1, 2, ... */
    protected static Map<Integer, UUID> lineup(Player... players) {
        Map<Integer, UUID> lineup = new HashMap<>();
        for (Player player : players) {
            lineup.put(lineup.size() + 1, player.getId());
        }
        return lineup;
    }

    protected Player player(Club club, String passNumber) {
        Player player = new Player();
        player.setClub(club);
        player.setFirstname("Sepp");
        player.setLastname("Maier");
        player.setPassNumber(passNumber);
        return players.save(player);
    }
}
