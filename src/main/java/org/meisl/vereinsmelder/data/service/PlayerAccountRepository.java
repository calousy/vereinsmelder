package org.meisl.vereinsmelder.data.service;

import java.util.Optional;
import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.PlayerAccount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerAccountRepository extends JpaRepository<PlayerAccount, UUID> {

    Optional<PlayerAccount> findByPlayer_Id(UUID playerId);
}
