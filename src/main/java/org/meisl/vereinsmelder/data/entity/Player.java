package org.meisl.vereinsmelder.data.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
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
    private LocalDate passValidUntil;

    /** Removed players are only hidden, so that old line-up cards stay complete. */
    private boolean active = true;

    /** Comes from the pass list and is therefore not editable here. */
    private boolean fromPassList;

    /** The last day counts as valid; an unknown date is never expired. */
    public boolean isPassExpiredOn(LocalDate day) {
        return day != null && passValidUntil != null && passValidUntil.isBefore(day);
    }

    /** Empty if the date is unknown. */
    public String getPassValidUntilText() {
        return passValidUntil == null ? "" : DateTimeFormatter.ofPattern("dd.MM.yyyy").format(passValidUntil);
    }

    public String getName() {
        return lastname + ", " + firstname;
    }
}
