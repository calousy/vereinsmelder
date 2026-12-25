package org.meisl.vereinsmelder.data.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.DataTest;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.Venue;
import org.springframework.beans.factory.annotation.Autowired;

class VenueServiceTest extends DataTest {

    @Autowired
    VenueService venues;
    @Autowired
    CompetitionService competitionService;

    Venue venue(String name) {
        Venue venue = new Venue();
        venue.setName(name);
        venue.setStreetNumber("12a");
        venue.setZip("01067");
        return venues.save(venue);
    }

    @Test
    void listsByNameAndKeepsLettersAndLeadingZeros() {
        String id = UUID.randomUUID().toString();
        venue("b " + id);
        venue("a " + id);
        assertThat(venues.list()).filteredOn(v -> v.getName().endsWith(id))
                .extracting(Venue::getName).containsExactly("a " + id, "b " + id);
        assertThat(venues.list()).filteredOn(v -> v.getName().endsWith(id)).allSatisfy(v -> {
            assertThat(v.getStreetNumber()).isEqualTo("12a");
            assertThat(v.getZip()).isEqualTo("01067");
        });
    }

    @Test
    void aCompetitionCanGetAndLoseItsVenue() {
        Venue venue = venue("Stockhalle");
        Competition competition = openCompetition();
        assertThat(competitionService.get(competition.getId()).orElseThrow().getVenue()).isNull();
        competition.setVenue(venue);
        competitionService.update(competition);
        assertThat(competitionService.get(competition.getId()).orElseThrow().getVenue()).isEqualTo(venue);
        competition.setVenue(null);
        competitionService.update(competition);
        assertThat(competitionService.get(competition.getId()).orElseThrow().getVenue()).isNull();
    }
}
