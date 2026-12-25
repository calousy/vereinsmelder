package org.meisl.vereinsmelder.data.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.PlayerAccount;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Links users to the players they are. The club has to confirm it; it gives no right to register teams. */
@Service
public class SpielerkontoService {

    /** @param player the player with this pass number in the user's club, null if there is none */
    public record Konto(UUID userId, String userName, String passNumber, Player player, boolean confirmed) {
    }

    private final PlayerAccountRepository accounts;
    private final PlayerRepository players;
    private final UserRepository users;

    public SpielerkontoService(PlayerAccountRepository accounts, PlayerRepository players, UserRepository users) {
        this.accounts = accounts;
        this.players = players;
        this.users = users;
    }

    /** Claims a pass number for the user's own account; an empty one gives up the claim. */
    @Transactional
    public void beantragen(UUID userId, String passNumber) {
        User user = users.findById(userId).orElseThrow();
        String number = passNumber == null ? "" : passNumber.strip();
        if (number.isEmpty()) {
            accounts.deleteById(userId);
            return;
        }
        if (user.getManagerOf() == null) {
            throw new MeldungException("Ihrem Konto ist noch kein Verein zugeordnet.");
        }
        if (number.length() > 50) {
            throw new MeldungException("Die Passnummer ist zu lang.");
        }
        PlayerAccount account = accounts.findById(userId).orElseGet(PlayerAccount::new);
        if (number.equals(account.getPassNumber())) {
            return;
        }
        account.setUserId(userId);
        account.setPassNumber(number);
        account.setPlayer(null);
        accounts.save(account);
    }

    public Optional<PlayerAccount> konto(User user) {
        return user == null ? Optional.empty() : accounts.findById(user.getId());
    }

    /** The confirmed player of this user, as long as both still belong to the same club. */
    public Optional<Player> spieler(User user) {
        return konto(user).map(PlayerAccount::getPlayer)
                .filter(player -> player.isActive() && player.getClub().equals(user.getManagerOf()));
    }

    /** All accounts of a club, those waiting for confirmation first. */
    public List<Konto> konten(Club club, User viewer) {
        pruefen(club, viewer);
        Map<UUID, User> clubUsers = users.findByManagerOf_Id(club.getId()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<String, Player> byNumber = byPassNumber(club);
        return accounts.findAllById(clubUsers.keySet()).stream().map(account -> {
            boolean confirmed = account.getPlayer() != null && account.getPlayer().isActive()
                    && account.getPlayer().getClub().equals(club);
            return new Konto(account.getUserId(), clubUsers.get(account.getUserId()).getFullName(),
                    account.getPassNumber(),
                    confirmed ? account.getPlayer() : byNumber.get(account.getPassNumber()), confirmed);
        }).sorted(Comparator.comparing(Konto::confirmed).thenComparing(Konto::userName)).toList();
    }

    /** @param playerId the player shown to the actor, so that nobody else is confirmed if the data changed since */
    @Transactional
    public void bestaetigen(UUID userId, UUID playerId, User actor) {
        User user = users.findById(userId).orElseThrow();
        pruefen(user.getManagerOf(), actor);
        PlayerAccount account = accounts.findById(userId)
                .orElseThrow(() -> new MeldungException("Dieses Spielerkonto gibt es nicht mehr."));
        Player player = byPassNumber(user.getManagerOf()).get(account.getPassNumber());
        if (player == null || !player.getId().equals(playerId)) {
            throw new MeldungException("Zur Passnummer " + account.getPassNumber()
                    + " passt kein Spieler mehr. Bitte laden Sie die Seite neu.");
        }
        if (accounts.findByPlayer_Id(playerId).filter(other -> !other.getUserId().equals(userId)).isPresent()) {
            throw new MeldungException(player.getName() + " hat schon ein bestätigtes Konto.");
        }
        account.setPlayer(player);
    }

    /** Refuses a claim or takes back a confirmation. */
    @Transactional
    public void entfernen(UUID userId, User actor) {
        pruefen(users.findById(userId).orElseThrow().getManagerOf(), actor);
        accounts.deleteById(userId);
    }

    private Map<String, Player> byPassNumber(Club club) {
        return players.findByClubAndActiveTrueOrderByLastnameAscFirstnameAsc(club).stream()
                .collect(Collectors.toMap(Player::getPassNumber, Function.identity(), (first, second) -> first));
    }

    private static void pruefen(Club club, User user) {
        if (user == null || club == null || !user.isAdmin() && !user.isApprovedFor(club)) {
            throw new MeldungException("Sie haben keinen Zugriff auf die Spielerkonten dieses Vereins.");
        }
    }
}
