package org.meisl.vereinsmelder.data.passlist;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.ClubRepository;
import org.meisl.vereinsmelder.data.service.PlayerRepository;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Brings the players in line with the pass list. */
@Service
public class PassListImportService {

    /**
     * @param imported players that are now in line with the list
     * @param hidden players no longer on the list
     * @param skipped rows without name or pass number
     * @param unknownClubs clubs on the list the app does not know, with their number of players
     */
    public record ImportResult(int imported, int hidden, int skipped, Map<String, Integer> unknownClubs) {
    }

    private final PassListSource source;
    private final PlayerRepository players;
    private final ClubRepository clubs;
    private final TransactionTemplate transaction;

    public PassListImportService(PassListSource source, PlayerRepository players, ClubRepository clubs,
                                 TransactionTemplate transaction) {
        this.source = source;
        this.players = players;
        this.clubs = clubs;
        this.transaction = transaction;
    }

    public boolean isConfigured() {
        return source.isConfigured();
    }

    public ImportResult importieren(User actor) {
        if (actor == null || !actor.isAdmin()) {
            throw new MeldungException("Nur der Administrator darf die Passliste abgleichen.");
        }
        List<PassListEntry> entries = source.load();
        if (entries.isEmpty()) {
            throw new PassListException("Die Passliste ist leer. Es wurde nichts geändert.");
        }
        return transaction.execute(status -> uebernehmen(entries));
    }

    private ImportResult uebernehmen(List<PassListEntry> entries) {
        Map<String, Club> clubsByName = new HashMap<>();
        List<Club> allClubs = clubs.findAll();
        allClubs.forEach(club -> clubsByName.put(key(club.getName()), club));
        // An explicit pass list name wins over a club that happens to be called the same.
        allClubs.stream().filter(club -> !key(club.getPassListName()).isEmpty())
                .forEach(club -> clubsByName.put(key(club.getPassListName()), club));

        Map<String, Player> listed = new HashMap<>();
        Map<String, Player> manual = new HashMap<>();
        for (Player player : players.findAll()) {
            if (player.isFromPassList()) {
                listed.put(player.getPassNumber(), player);
            } else if (player.isActive()) {
                manual.put(player.getClub().getId() + player.getPassNumber(), player);
            }
        }

        Set<Player> seen = new HashSet<>();
        Map<String, Integer> unknownClubs = new TreeMap<>();
        int skipped = 0;
        for (PassListEntry entry : entries) {
            if (entry.passNumber().isEmpty() || entry.lastname().isEmpty()) {
                skipped++;
                continue;
            }
            Club club = clubsByName.get(key(entry.clubName()));
            if (club == null) {
                unknownClubs.merge(entry.clubName(), 1, Integer::sum);
                continue;
            }
            Player byHand = manual.get(club.getId() + entry.passNumber());
            Player player = listed.get(entry.passNumber());
            if (player == null) {
                player = byHand != null ? byHand : new Player();
            } else if (byHand != null) {
                byHand.setActive(false);
            }
            player.setClub(club);
            player.setFirstname(entry.firstname());
            player.setLastname(entry.lastname());
            player.setPassNumber(entry.passNumber());
            player.setPassValidUntil(entry.validUntil());
            player.setFromPassList(true);
            player.setActive(true);
            player = players.save(player);
            listed.put(entry.passNumber(), player);
            seen.add(player);
        }

        int hidden = 0;
        for (Player player : listed.values()) {
            if (player.isActive() && !seen.contains(player)) {
                player.setActive(false);
                hidden++;
            }
        }
        return new ImportResult(seen.size(), hidden, skipped, unknownClubs);
    }

    /** "DJK-SG Ramsau" and "DJK SG Ramsau" are the same club. */
    private static String key(String name) {
        return name == null ? "" : name.toLowerCase(Locale.GERMAN).replaceAll("[^\\p{L}\\p{N}]", "");
    }
}
