package org.meisl.vereinsmelder.components;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.theme.lumo.LumoUtility;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.service.LineupService;

/** Picks the players of a line-up card. Stays open if saving is refused. */
public class LineupDialog extends Dialog {

    public LineupDialog(String title, String saveText, LocalDate day, Collection<Player> available,
                        Set<Player> selected, Consumer<Set<UUID>> save) {
        setHeaderTitle(title);
        setWidth("min(32rem, 95vw)");

        // Players who left the club stay selectable on the cards they are already on.
        Set<Player> choices = new LinkedHashSet<>(available);
        choices.addAll(selected);

        MultiSelectComboBox<Player> select = new MultiSelectComboBox<>("Startkarte");
        select.setItems(choices);
        select.setItemLabelGenerator(p -> p.getName() + " (" + p.getPassNumber()
                + (p.getPassValidUntil() == null ? "" : (p.isPassExpiredOn(day) ? ", nur gültig bis " : ", gültig bis ")
                        + p.getPassValidUntilText()) + ")");
        select.setValue(selected);
        select.setSelectedItemsOnTop(true);
        select.setWidthFull();
        select.setHelperText(choices.isEmpty()
                ? "Für diesen Verein sind noch keine Spieler hinterlegt."
                : "Freiwillig, höchstens " + LineupService.MAX_PLAYERS + " Spieler. Bis zum Wettbewerbstag änderbar.");
        Paragraph warning = new Paragraph();
        warning.getElement().setAttribute("role", "status");
        warning.addClassNames(LumoUtility.TextColor.ERROR, LumoUtility.FontSize.SMALL);
        warnen(warning, selected, day);
        add(select, warning);

        Button saveButton = new Button(saveText, event -> {
            Set<UUID> ids = select.getValue().stream().map(Player::getId).collect(Collectors.toSet());
            if (Meldungen.versuchen(() -> save.accept(ids))) {
                close();
            }
        });
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        select.setErrorMessage("Höchstens " + LineupService.MAX_PLAYERS + " Spieler. Bitte jemanden abwählen.");
        select.setManualValidation(true);
        select.addValueChangeListener(event -> {
            boolean tooMany = event.getValue().size() > LineupService.MAX_PLAYERS;
            select.setInvalid(tooMany);
            saveButton.setEnabled(!tooMany);
            warnen(warning, event.getValue(), day);
        });
        getFooter().add(new Button("Abbrechen", event -> close()), saveButton);
    }

    /** Only a hint: the pass may have been renewed since the last import. */
    private static void warnen(Paragraph warning, Set<Player> selected, LocalDate day) {
        String expired = selected.stream().filter(p -> p.isPassExpiredOn(day))
                .map(p -> p.getName() + " (gültig bis " + p.getPassValidUntilText() + ")").sorted()
                .collect(Collectors.joining("; "));
        warning.setVisible(!expired.isEmpty());
        warning.setText(expired.isEmpty() ? "" : "Achtung, am Wettbewerbstag ("
                + DateTimeFormatter.ofPattern("dd.MM.yyyy").format(day) + ") ist der Pass abgelaufen: " + expired
                + ". Speichern ist trotzdem möglich.");
    }
}
