package org.meisl.vereinsmelder.data.entity;

import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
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

    /** The line-up card. Lazy: load it with TeamRepository#findActiveWithPlayers. */
    @ManyToMany
    @JoinTable(name = "team_player", joinColumns = @JoinColumn(name = "team_id"),
            inverseJoinColumns = @JoinColumn(name = "player_id"))
    private Set<Player> players = new HashSet<>();
}
