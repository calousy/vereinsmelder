package org.meisl.vereinsmelder.data.service;

import java.util.List;
import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerRepository extends JpaRepository<Player, UUID> {

    List<Player> findByClubAndActiveTrueOrderByLastnameAscFirstnameAsc(Club club);
}
