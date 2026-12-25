package org.meisl.vereinsmelder.data.service;

import java.util.Optional;
import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.PasswordReset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PasswordResetRepository extends JpaRepository<PasswordReset, UUID> {

    Optional<PasswordReset> findByTokenHash(String tokenHash);

    /** Returns the number of deleted rows, so that only one of two simultaneous attempts wins. */
    @Modifying
    @Query("delete from PasswordReset r where r.userId = :userId")
    int removeByUserId(UUID userId);
}
