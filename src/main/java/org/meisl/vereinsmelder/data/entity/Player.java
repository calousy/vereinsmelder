package org.meisl.vereinsmelder.data.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Player extends AbstractEntity {

    @ManyToOne
    private Club club;
    private String firstname;
    private String lastname;
    private String passNumber;

    /** Removed players are only hidden, so that old line-up cards stay complete. */
    private boolean active = true;

    /** Comes from the pass list and is therefore not editable here. */
    private boolean fromPassList;

    public String getName() {
        return lastname + ", " + firstname;
    }
}
