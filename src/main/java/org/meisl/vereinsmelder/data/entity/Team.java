package org.meisl.vereinsmelder.data.entity;

import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKeyColumn;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class Team extends AbstractEntity {

    private String name;

    @ManyToOne
    private Club club;

    @ManyToOne
    private Competition competition;

    private boolean enabled = true;

    private LocalDateTime registered = LocalDateTime.now();
    private LocalDateTime updated = LocalDateTime.now();

    /** The line-up card: players by row number, starting with 1. Lazy: load it with TeamRepository#findActiveWithPlayers. */
    @ManyToMany
    @JoinTable(name = "lineup", joinColumns = @JoinColumn(name = "team_id"),
            inverseJoinColumns = @JoinColumn(name = "player_id"))
    @MapKeyColumn(name = "row_nr")
    private Map<Integer, Player> lineup = new HashMap<>();

    public Collection<Player> getPlayers() {
        return lineup.values();
    }
}
