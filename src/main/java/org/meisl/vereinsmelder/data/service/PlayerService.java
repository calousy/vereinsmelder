package org.meisl.vereinsmelder.data.service;

import java.util.List;
import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerService {

    private final PlayerRepository repository;

    public PlayerService(PlayerRepository repository) {
        this.repository = repository;
    }

    public List<Player> list(Club club, User viewer) {
        pruefen(club, viewer);
        return repository.findByClubAndActiveTrueOrderByLastnameAscFirstnameAsc(club);
    }

    /** Saves a player entered by hand; players from the pass list are read-only. */
    @Transactional
    public Player save(Player player, User actor) {
        pruefen(player.getClub(), actor);
        if (player.getId() != null) {
            bearbeitbar(player.getId(), actor);
        }
        player.setFirstname(pflicht(player.getFirstname(), "Vorname"));
        player.setLastname(pflicht(player.getLastname(), "Nachname"));
        player.setPassNumber(pflicht(player.getPassNumber(), "Passnummer"));
        boolean taken = repository.findByClubAndActiveTrueOrderByLastnameAscFirstnameAsc(player.getClub()).stream()
                .anyMatch(p -> p.getPassNumber().equals(player.getPassNumber()) && !p.equals(player));
        if (taken) {
            throw new MeldungException("Die Passnummer " + player.getPassNumber() + " gibt es in diesem Verein schon.");
        }
        return repository.save(player);
    }

    @Transactional
    public void remove(UUID playerId, User actor) {
        bearbeitbar(playerId, actor).setActive(false);
    }

    private Player bearbeitbar(UUID playerId, User actor) {
        Player stored = repository.findById(playerId).orElseThrow();
        pruefen(stored.getClub(), actor);
        if (stored.isFromPassList()) {
            throw new MeldungException("Dieser Spieler kommt aus der Passliste und kann hier nicht geändert werden.");
        }
        return stored;
    }

    private static String pflicht(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new MeldungException(field + " fehlt.");
        }
        return value.strip();
    }

    private static void pruefen(Club club, User user) {
        if (user == null || !user.isAdmin() && !user.isApprovedFor(club)) {
            throw new MeldungException("Sie haben keinen Zugriff auf die Spieler dieses Vereins.");
        }
    }
}
