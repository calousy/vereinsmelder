package org.meisl.vereinsmelder.data.service;

import java.util.List;
import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.RegistrationEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistrationEventRepository extends JpaRepository<RegistrationEvent, UUID> {

    List<RegistrationEvent> findByCompetitionIdOrderByHappenedAtDesc(UUID competitionId);

    List<RegistrationEvent> findByCompetitionIdAndClubIdOrderByHappenedAtDesc(UUID competitionId, UUID clubId);
}
