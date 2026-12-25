package org.meisl.vereinsmelder.components;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import java.text.DateFormatSymbols;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.service.PlayerService;
import org.meisl.vereinsmelder.security.AuthenticatedUser;

/** The players of one club. */
public class PlayersPanel extends VerticalLayout {

    private final Club club;
    private final PlayerService playerService;
    private final AuthenticatedUser authenticatedUser;
    private final Grid<Player> grid = new Grid<>();

    public PlayersPanel(Club club, PlayerService playerService, AuthenticatedUser authenticatedUser) {
        this.club = club;
        this.playerService = playerService;
        this.authenticatedUser = authenticatedUser;
        setPadding(false);

        Button addButton = new Button("Spieler hinzufügen", VaadinIcon.PLUS.create(), event -> edit(new Player()));

        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.addColumn(Player::getLastname).setHeader("Name").setSortable(true);
        grid.addColumn(Player::getFirstname).setHeader("Vorname").setSortable(true);
        grid.addColumn(Player::getPassNumber).setHeader("Passnummer").setSortable(true);
        grid.addColumn(Player::getPassValidUntilText).setHeader("Pass gültig bis").setSortable(true)
                .setComparator(Comparator.comparing(Player::getPassValidUntil,
                        Comparator.nullsLast(Comparator.naturalOrder())));
        grid.addComponentColumn(player -> {
            if (player.isFromPassList()) {
                return new Span("aus Passliste");
            }
            Button editButton = new Button(VaadinIcon.EDIT.create(), event -> edit(player));
            editButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
            editButton.setAriaLabel("Spieler bearbeiten");
            Button removeButton = new Button(VaadinIcon.TRASH.create(), event -> remove(player));
            removeButton.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR);
            removeButton.setAriaLabel("Spieler entfernen");
            return new HorizontalLayout(editButton, removeButton);
        }).setFlexGrow(0).setAutoWidth(true);
        grid.setEmptyStateText("Noch keine Spieler hinterlegt.");

        add(addButton, grid);
        refresh();
    }

    private void refresh() {
        Meldungen.versuchen(() -> grid.setItems(playerService.list(club, authenticatedUser.get().orElse(null))));
    }

    private void edit(Player player) {
        TextField firstname = new TextField("Vorname");
        TextField lastname = new TextField("Name");
        TextField passNumber = new TextField("Passnummer");
        DatePicker validUntil = new DatePicker("Pass gültig bis");
        validUntil.setI18n(germanCalendar());
        validUntil.setValue(player.getPassValidUntil());
        firstname.setValue(player.getFirstname() == null ? "" : player.getFirstname());
        lastname.setValue(player.getLastname() == null ? "" : player.getLastname());
        passNumber.setValue(player.getPassNumber() == null ? "" : player.getPassNumber());

        Dialog dialog = new Dialog(player.getId() == null ? "Spieler hinzufügen" : "Spieler bearbeiten");
        dialog.add(new FormLayout(firstname, lastname, passNumber, validUntil));
        Button saveButton = new Button("Speichern", event -> {
            Player edited = new Player();
            edited.setId(player.getId());
            edited.setClub(club);
            edited.setFirstname(firstname.getValue());
            edited.setLastname(lastname.getValue());
            edited.setPassNumber(passNumber.getValue());
            edited.setPassValidUntil(validUntil.getValue());
            if (Meldungen.versuchen(() -> playerService.save(edited, authenticatedUser.get().orElse(null)))) {
                dialog.close();
                refresh();
            }
        });
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(new Button("Abbrechen", event -> dialog.close()), saveButton);
        dialog.open();
    }

    private static DatePicker.DatePickerI18n germanCalendar() {
        DateFormatSymbols german = DateFormatSymbols.getInstance(Locale.GERMANY);
        return new DatePicker.DatePickerI18n()
                .setMonthNames(List.of(german.getMonths()).subList(0, 12))
                .setWeekdays(List.of(german.getWeekdays()).subList(1, 8))
                .setWeekdaysShort(List.of("So", "Mo", "Di", "Mi", "Do", "Fr", "Sa"))
                .setFirstDayOfWeek(1)
                .setDateFormat("dd.MM.yyyy")
                .setToday("Heute")
                .setCancel("Abbrechen");
    }

    private void remove(Player player) {
        ConfirmDialog dialog = new ConfirmDialog("Spieler entfernen",
                player.getName() + " aus der Spielerliste entfernen? Bestehende Startkarten bleiben unverändert.",
                "Entfernen", event -> {
            Meldungen.versuchen(() -> playerService.remove(player.getId(), authenticatedUser.get().orElse(null)));
            refresh();
        });
        dialog.setCancelable(true);
        dialog.setCancelText("Abbrechen");
        dialog.open();
    }
}
