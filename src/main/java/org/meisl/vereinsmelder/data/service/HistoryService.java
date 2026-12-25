package org.meisl.vereinsmelder.data.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.RegistrationEvent;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.entity.User;
import org.springframework.stereotype.Service;

@Service
public class HistoryService {

    private final RegistrationEventRepository repository;
    private final Clock clock;

    public HistoryService(RegistrationEventRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    RegistrationEvent record(RegistrationEvent.Type type, Team team, User actor) {
        RegistrationEvent event = new RegistrationEvent();
        event.setType(type);
        event.setCompetitionId(team.getCompetition().getId());
        event.setClubId(team.getClub().getId());
        event.setTeamId(team.getId());
        event.setTeamName(team.getName());
        event.setHappenedAt(LocalDateTime.now(clock));
        event.setActorName(actor.getFullName());
        event.setByAdmin(!actor.isApprovedFor(team.getClub()));
        return repository.save(event);
    }

    /** Newest first. Admins see everything, clubs their own entries, everybody else nothing. */
    public List<RegistrationEvent> verlauf(UUID competitionId, User viewer) {
        if (viewer == null) {
            return List.of();
        }
        if (viewer.isAdmin()) {
            return repository.findByCompetitionIdOrderByHappenedAtDesc(competitionId);
        }
        if (viewer.isApprovedFor(viewer.getManagerOf())) {
            return repository.findByCompetitionIdAndClubIdOrderByHappenedAtDesc(competitionId,
                    viewer.getManagerOf().getId());
        }
        return List.of();
    }
}
