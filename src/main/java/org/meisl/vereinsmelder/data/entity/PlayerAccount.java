package org.meisl.vereinsmelder.data.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.sql.Types;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;

/** Which player a user claims to be. The player is set once somebody from the club has confirmed it. */
@Entity
@Getter
@Setter
public class PlayerAccount {

    @Id
    @JdbcTypeCode(Types.VARCHAR)
    private UUID userId;
    private String passNumber;
    @ManyToOne
    private Player player;
}
