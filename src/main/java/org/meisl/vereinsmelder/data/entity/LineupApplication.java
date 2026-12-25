package org.meisl.vereinsmelder.data.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** A player would like to be on the line-up card for a competition. */
@Entity
@Getter
@Setter
public class LineupApplication extends AbstractEntity {

    @ManyToOne
    private Competition competition;
    @ManyToOne
    private Player player;
    private LocalDateTime createdAt;
}
