package org.meisl.vereinsmelder.views.masterdata.venue;

import static org.assertj.core.api.Assertions.assertThat;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.textfield.TextField;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.entity.Venue;

class EditVenueDialogTest {

    final List<Venue> saved = new ArrayList<>();
    final Venue venue = new Venue();

    static Stream<Component> all(Component root) {
        return Stream.concat(Stream.of(root), root.getChildren().flatMap(EditVenueDialogTest::all));
    }

    static void enter(EditVenueDialog dialog, String label, String value) {
        all(dialog).filter(TextField.class::isInstance).map(TextField.class::cast)
                .filter(field -> label.equals(field.getLabel())).findFirst().orElseThrow().setValue(value);
    }

    @Test
    void savesWhatWasEntered() {
        EditVenueDialog dialog = new EditVenueDialog(venue, saved::add);
        enter(dialog, "Name", " Stockhalle ");
        enter(dialog, "Hausnummer", "12a");
        enter(dialog, "PLZ", "01067");
        dialog.save();
        assertThat(saved).containsExactly(venue);
        assertThat(venue.getName()).isEqualTo("Stockhalle");
        assertThat(venue.getStreetNumber()).isEqualTo("12a");
        assertThat(venue.getZip()).isEqualTo("01067");
        assertThat(venue.getStreet()).isNull();
    }

    @Test
    void needsANameAndLeavesTheVenueAloneOtherwise() {
        venue.setName("Stockhalle");
        EditVenueDialog dialog = new EditVenueDialog(venue, saved::add);
        enter(dialog, "Name", "  ");
        enter(dialog, "Ortschaft", "Mehring");
        dialog.save();
        assertThat(saved).isEmpty();
        assertThat(venue.getName()).isEqualTo("Stockhalle");
        assertThat(venue.getToponym()).isNull();
    }
}
