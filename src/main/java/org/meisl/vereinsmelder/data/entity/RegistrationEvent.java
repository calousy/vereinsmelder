package org.meisl.vereinsmelder.data.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;

/**
 * One line of a competition's history. Names are copied, so the entry still reads the same after a user or team
 * changed. Entries are only ever added.
 */
@Entity
@Getter
@Setter
public class RegistrationEvent extends AbstractEntity {

    public enum Type {
        REGISTERED, WITHDRAWN, LINEUP_CHANGED
    }

    @JdbcTypeCode(Types.VARCHAR)
    private UUID competitionId;
    @JdbcTypeCode(Types.VARCHAR)
    private UUID clubId;
    @JdbcTypeCode(Types.VARCHAR)
    private UUID teamId;
    private String teamName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(Types.VARCHAR)
    private Type type;

    private LocalDateTime happenedAt;

    /** Null for registrations from before the history existed. */
    private String actorName;
    private boolean byAdmin;
}
