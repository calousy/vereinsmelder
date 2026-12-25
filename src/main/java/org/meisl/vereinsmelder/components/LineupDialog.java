package org.meisl.vereinsmelder.components;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.theme.lumo.LumoUtility;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.service.LineupService;

/** One field for each row of a line-up card. Stays open if saving is refused. */
public class LineupDialog extends Dialog {

    private final List<ComboBox<Player>> rows = new ArrayList<>();
    private final Paragraph warning = new Paragraph();
    private final Button saveButton;
    private final LocalDate day;
    private final Set<Player> applicants;

    /**
     * @param applicants players who asked for a place; they are listed first
     * @param lineup the players by row number, starting with 1
     */
    public LineupDialog(String title, String saveText, LocalDate day, Collection<Player> available,
                        Set<Player> applicants, Map<Integer, Player> lineup, Consumer<Map<Integer, UUID>> save) {
        this.day = day;
        this.applicants = applicants;
        setHeaderTitle(title);
        setWidth("min(36rem, 95vw)");

        // Players who left the club stay selectable on the cards they are already on.
        Set<Player> choices = new LinkedHashSet<>(available.stream()
                .sorted(Comparator.comparing(player -> !applicants.contains(player))).toList());
        choices.addAll(lineup.values());

        add(new Paragraph(choices.isEmpty()
                ? "Für diesen Verein sind noch keine Spieler hinterlegt."
                : "Freiwillig, Zeilen dürfen leer bleiben. Bis zum Wettbewerbstag änderbar."));
        for (int row = 1; row <= LineupService.ROWS; row++) {
            ComboBox<Player> select = new ComboBox<>(row + " " + label(row));
            select.setItems(choices);
            select.setItemLabelGenerator(this::describe);
            select.setValue(lineup.get(row));
            select.setClearButtonVisible(true);
            select.setManualValidation(true);
            select.setWidthFull();
            select.addValueChangeListener(event -> check());
            rows.add(select);
            add(select);
        }
        warning.getElement().setAttribute("role", "status");
        warning.addClassNames(LumoUtility.TextColor.ERROR, LumoUtility.FontSize.SMALL);
        add(warning);

        saveButton = new Button(saveText, event -> {
            Map<Integer, UUID> ids = new TreeMap<>();
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i).getValue() != null) {
                    ids.put(i + 1, rows.get(i).getValue().getId());
                }
            }
            if (Meldungen.versuchen(() -> save.accept(ids))) {
                close();
            }
        });
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(new Button("Abbrechen", event -> close()), saveButton);
        check();
    }

    private static String label(int row) {
        return switch (row) {
            case 1 -> "Mannschaftsführer(in)";
            case 2 -> "Ersatz-Mannschaftsführer(in)";
            default -> "Spieler(in)";
        };
    }

    private String describe(Player player) {
        return player.getName() + (applicants.contains(player) ? " – beworben" : "") + " (" + player.getPassNumber() + (player.getPassValidUntil() == null ? ""
                : (player.isPassExpiredOn(day) ? ", nur gültig bis " : ", gültig bis ")
                        + player.getPassValidUntilText()) + ")";
    }

    private void check() {
        List<Player> selected = rows.stream().map(ComboBox::getValue).toList();
        boolean valid = true;
        for (int i = 0; i < rows.size(); i++) {
            Player player = selected.get(i);
            int first = player == null ? i : selected.indexOf(player);
            rows.get(i).setErrorMessage("Steht schon in Zeile " + (first + 1) + ".");
            rows.get(i).setInvalid(first < i);
            valid &= first == i;
        }
        saveButton.setEnabled(valid);

        // Only a hint: the pass may have been renewed since the last import.
        String expired = selected.stream().filter(p -> p != null && p.isPassExpiredOn(day)).distinct()
                .map(p -> p.getName() + " (gültig bis " + p.getPassValidUntilText() + ")")
                .collect(Collectors.joining("; "));
        warning.setVisible(!expired.isEmpty());
        warning.setText(expired.isEmpty() ? "" : "Achtung, am Wettbewerbstag ("
                + DateTimeFormatter.ofPattern("dd.MM.yyyy").format(day) + ") ist der Pass abgelaufen: " + expired
                + ". Speichern ist trotzdem möglich.");
    }
}
