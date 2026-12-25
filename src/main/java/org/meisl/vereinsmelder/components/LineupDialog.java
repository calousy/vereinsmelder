package org.meisl.vereinsmelder.components;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.meisl.vereinsmelder.data.entity.Player;

/** Picks the players of a line-up card. Stays open if saving is refused. */
public class LineupDialog extends Dialog {

    public LineupDialog(String title, String saveText, Collection<Player> available, Set<Player> selected,
                        Consumer<Set<UUID>> save) {
        setHeaderTitle(title);
        setWidth("min(32rem, 95vw)");

        // Players who left the club stay selectable on the cards they are already on.
        Set<Player> choices = new LinkedHashSet<>(available);
        choices.addAll(selected);

        MultiSelectComboBox<Player> select = new MultiSelectComboBox<>("Startkarte");
        select.setItems(choices);
        select.setItemLabelGenerator(p -> p.getName() + " (" + p.getPassNumber() + ")");
        select.setValue(selected);
        select.setSelectedItemsOnTop(true);
        select.setWidthFull();
        select.setHelperText(choices.isEmpty()
                ? "Für diesen Verein sind noch keine Spieler hinterlegt."
                : "Freiwillig. Bis zum Wettbewerbstag änderbar.");
        add(select);

        Button saveButton = new Button(saveText, event -> {
            Set<UUID> ids = select.getValue().stream().map(Player::getId).collect(Collectors.toSet());
            if (Meldungen.versuchen(() -> save.accept(ids))) {
                close();
            }
        });
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(new Button("Abbrechen", event -> close()), saveButton);
    }
}
