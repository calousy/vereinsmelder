package org.meisl.vereinsmelder.data.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;

/** An open link for a new password; at most one per user. Only a hash of the link's token is stored. */
@Entity
@Getter
@Setter
public class PasswordReset {

    @Id
    @JdbcTypeCode(Types.VARCHAR)
    private UUID userId;
    private String tokenHash;
    private LocalDateTime createdAt;
}
