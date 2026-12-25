package org.meisl.vereinsmelder.components;

import static org.assertj.core.api.Assertions.assertThat;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.html.Paragraph;
import java.time.LocalDate;
import java.util.List;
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

    LineupDialog dialog(LocalDate day, Set<Player> selected) {
        return new LineupDialog("Titel", "Speichern", day, List.of(expired, lastDay, unknown), selected, ids -> { });
    }

    static Paragraph warning(Component dialog) {
        return dialog.getChildren().filter(Paragraph.class::isInstance).map(Paragraph.class::cast)
                .findFirst().orElseThrow();
    }

    @Test
    @SuppressWarnings("unchecked")
    void warnsWhileAPlayerWithAnExpiredPassIsSelected() {
        LineupDialog dialog = dialog(DAY, Set.of(lastDay, unknown));
        assertThat(warning(dialog).isVisible()).isFalse();

        MultiSelectComboBox<Player> select = (MultiSelectComboBox<Player>) dialog.getChildren()
                .filter(MultiSelectComboBox.class::isInstance).findFirst().orElseThrow();
        select.setValue(Set.of(expired, lastDay));
        assertThat(warning(dialog).isVisible()).isTrue();
        assertThat(warning(dialog).getText()).contains("14.01.2027", "Abgelaufen, Sepp (gültig bis 13.01.2027)")
                .doesNotContain("Gerade");

        select.setValue(Set.of(lastDay));
        assertThat(warning(dialog).isVisible()).isFalse();
    }

    @Test
    void warnsRightAwayForAnExistingCardButNotWithoutADate() {
        assertThat(warning(dialog(DAY, Set.of(expired))).isVisible()).isTrue();
        assertThat(warning(dialog(null, Set.of(expired))).isVisible()).isFalse();
    }
}
