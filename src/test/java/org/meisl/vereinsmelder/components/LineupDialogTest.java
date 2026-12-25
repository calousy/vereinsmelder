package org.meisl.vereinsmelder.components;

import static org.assertj.core.api.Assertions.assertThat;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Paragraph;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.entity.Player;

class LineupDialogTest {

    static final LocalDate DAY = LocalDate.of(2027, 1, 14);

    final Player expired = player("Abgelaufen", DAY.minusDays(1));
    final Player lastDay = player("Gerade", DAY);
    final Player unknown = player("Unbekannt", null);

    static Player player(String lastname, LocalDate validUntil) {
        Player player = new Player();
        player.setId(UUID.randomUUID());
        player.setFirstname("Sepp");
        player.setLastname(lastname);
        player.setPassNumber("20/1");
        player.setPassValidUntil(validUntil);
        return player;
    }

    LineupDialog dialog(LocalDate day, Map<Integer, Player> selected) {
        return new LineupDialog("Titel", "Speichern", day, List.of(expired, lastDay, unknown), Set.of(unknown), selected, ids -> { });
    }

    static Paragraph warning(Component dialog) {
        return dialog.getChildren().filter(Paragraph.class::isInstance).map(Paragraph.class::cast)
                .reduce((first, last) -> last).orElseThrow();
    }

    @SuppressWarnings("unchecked")
    static List<ComboBox<Player>> rows(Component dialog) {
        return dialog.getChildren().filter(ComboBox.class::isInstance).map(c -> (ComboBox<Player>) c).toList();
    }

    @Test
    void listsApplicantsFirstAndMarksThem() {
        ComboBox<Player> row = rows(dialog(DAY, Map.of())).getFirst();
        assertThat(row.getListDataView().getItems()).containsExactly(unknown, expired, lastDay);
        assertThat(row.getItemLabelGenerator().apply(unknown)).contains("beworben");
        assertThat(row.getItemLabelGenerator().apply(lastDay)).doesNotContain("beworben");
    }

    @Test
    void offersSixRowsAndRefusesTheSamePlayerTwice() {
        LineupDialog dialog = dialog(DAY, Map.of(1, lastDay, 4, unknown));
        assertThat(rows(dialog)).extracting(ComboBox::getValue)
                .containsExactly(lastDay, null, null, unknown, null, null);
        assertThat(rows(dialog).getFirst().getLabel()).contains("Mannschaftsführer");

        rows(dialog).get(3).setValue(lastDay);
        assertThat(rows(dialog)).extracting(ComboBox::isInvalid)
                .containsExactly(false, false, false, true, false, false);
        rows(dialog).get(0).setValue(unknown);
        assertThat(rows(dialog)).noneMatch(ComboBox::isInvalid);
    }

    @Test
    void warnsWhileAPlayerWithAnExpiredPassIsSelected() {
        LineupDialog dialog = dialog(DAY, Map.of(1, lastDay, 2, unknown));
        assertThat(warning(dialog).isVisible()).isFalse();

        rows(dialog).get(4).setValue(expired);
        assertThat(warning(dialog).isVisible()).isTrue();
        assertThat(warning(dialog).getText()).contains("14.01.2027", "Abgelaufen, Sepp (gültig bis 13.01.2027)")
                .doesNotContain("Gerade");

        rows(dialog).get(4).clear();
        assertThat(warning(dialog).isVisible()).isFalse();
    }

    @Test
    void warnsRightAwayForAnExistingCardButNotWithoutADate() {
        assertThat(warning(dialog(DAY, Map.of(3, expired))).isVisible()).isTrue();
        assertThat(warning(dialog(null, Map.of(3, expired))).isVisible()).isFalse();
    }
}
