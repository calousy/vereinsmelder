package org.meisl.vereinsmelder.data.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class VenueTest {

    @Test
    void describesNameAndAddress() {
        Venue venue = new Venue();
        venue.setName("Stockhalle");
        assertThat(venue.getDescription()).isEqualTo("Stockhalle");

        venue.setStreet("Hauptstr.");
        venue.setStreetNumber("12a");
        venue.setAddition("Eingang Nord");
        venue.setZip("01067");
        venue.setToponym("Dresden");
        assertThat(venue.getDescription()).isEqualTo("Stockhalle, Hauptstr. 12a, Eingang Nord, 01067 Dresden");
    }

    @Test
    void leavesOutWhatIsMissing() {
        Venue venue = new Venue();
        venue.setName("Stockhalle");
        venue.setStreet(" ");
        venue.setToponym("Mehring");
        assertThat(venue.getDescription()).isEqualTo("Stockhalle, Mehring");
    }

    @Test
    void mapLinkIsEncoded() {
        Venue venue = new Venue();
        venue.setName("Eis & Stock");
        venue.setToponym("Mühldorf");
        assertThat(venue.getMapLink())
                .isEqualTo("https://www.google.com/maps/search/?api=1&query=Eis+%26+Stock%2C+M%C3%BChldorf");
    }
}
