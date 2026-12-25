package org.meisl.vereinsmelder.views.competition;

import static org.assertj.core.api.Assertions.assertThat;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.datetimepicker.DateTimePicker;
import com.vaadin.flow.component.textfield.TextField;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.Venue;

class EditCompetitionDialogTest {

    final List<Competition> saved = new ArrayList<>();
    final Competition competition = new Competition();
    final Venue venue = new Venue();

    static Stream<Component> all(Component root) {
        return Stream.concat(Stream.of(root), root.getChildren().flatMap(EditCompetitionDialogTest::all));
    }

    static <T> T field(EditCompetitionDialog dialog, Class<T> type) {
        return all(dialog).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    EditCompetitionDialog dialog() {
        venue.setId(UUID.randomUUID());
        venue.setName("Stockhalle");
        return new EditCompetitionDialog(competition, List.of(venue), saved::add);
    }

    @Test
    @SuppressWarnings("unchecked")
    void savesAllEntriesTogether() {
        EditCompetitionDialog dialog = dialog();
        field(dialog, TextField.class).setValue("Kreispokal");
        field(dialog, DatePicker.class).setValue(LocalDate.of(2027, 1, 17));
        field(dialog, ComboBox.class).setValue(venue);
        field(dialog, DateTimePicker.class).setValue(LocalDateTime.of(2027, 1, 10, 18, 0));
        assertThat(competition.getName()).isNull();
        dialog.save();
        assertThat(saved).containsExactly(competition);
        assertThat(competition.getName()).isEqualTo("Kreispokal");
        assertThat(competition.getDate()).isEqualTo("2027-01-17");
        assertThat(competition.getVenue()).isEqualTo(venue);
        assertThat(competition.getRegistrationEnd()).isEqualTo("2027-01-10T18:00");
    }

    @Test
    void keepsWhatWasNotTouched() {
        competition.setName("Kreispokal");
        competition.setCategory("Alte Kategorie");
        dialog().save();
        assertThat(competition.getCategory()).isEqualTo("Alte Kategorie");
        assertThat(competition.getDate()).isNull();
        assertThat(competition.getVenue()).isNull();
    }

    @Test
    void readsGermanDates() {
        assertThat(field(dialog(), DatePicker.class).getI18n().getDateFormats()).containsExactly("dd.MM.yyyy");
    }
}
