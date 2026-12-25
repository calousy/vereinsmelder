package org.meisl.vereinsmelder.data.service;

import java.util.UUID;
import org.meisl.vereinsmelder.data.entity.Venue;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VenueRepository extends JpaRepository<Venue, UUID> {
}
