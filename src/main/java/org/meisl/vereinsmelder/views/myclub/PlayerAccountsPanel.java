package org.meisl.vereinsmelder.views.myclub;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import org.meisl.vereinsmelder.components.Meldungen;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.service.SpielerkontoService;
import org.meisl.vereinsmelder.data.service.SpielerkontoService.Konto;
import org.meisl.vereinsmelder.security.AuthenticatedUser;

/** Confirms which users are which players. */
class PlayerAccountsPanel extends VerticalLayout {

    private final Club club;
    private final SpielerkontoService service;
    private final AuthenticatedUser authenticatedUser;
    private final Grid<Konto> grid = new Grid<>();

    PlayerAccountsPanel(Club club, SpielerkontoService service, AuthenticatedUser authenticatedUser) {
        this.club = club;
        this.service = service;
        this.authenticatedUser = authenticatedUser;
        setPadding(false);

        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.setAllRowsVisible(true);
        grid.setEmptyStateText("Noch kein Spieler hat sich registriert.");
        grid.addColumn(Konto::userName).setHeader("Benutzer").setAutoWidth(true);
        grid.addColumn(Konto::passNumber).setHeader("Passnummer").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(konto -> konto.player() == null ? "nicht in der Spielerliste" : konto.player().getName())
                .setHeader("Spieler zur Passnummer").setAutoWidth(true);
        grid.addComponentColumn(this::createActions).setAutoWidth(true).setFlexGrow(0);
        add(new Paragraph("Wer bestätigt ist, kann sich um einen Platz auf der Startkarte bewerben, aber nichts melden "
                + "oder ändern. Bestätigen Sie nur, wenn Sie sicher sind, dass Benutzer und Spieler dieselbe Person "
                + "sind."), grid);
        refresh();
    }

    private HorizontalLayout createActions(Konto konto) {
        HorizontalLayout actions = new HorizontalLayout();
        if (!konto.confirmed()) {
            Button confirm = new Button("Bestätigen", event -> act(() -> service.bestaetigen(konto.userId(),
                    konto.player().getId(), authenticatedUser.get().orElse(null))));
            confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
            confirm.setEnabled(konto.player() != null);
            actions.add(confirm);
        }
        Button remove = new Button(konto.confirmed() ? "Bestätigung aufheben" : "Ablehnen", event -> act(() ->
                service.entfernen(konto.userId(), authenticatedUser.get().orElse(null))));
        remove.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
        actions.add(remove);
        return actions;
    }

    private void act(Runnable action) {
        Meldungen.versuchen(action);
        refresh();
    }

    private void refresh() {
        Meldungen.versuchen(() -> grid.setItems(service.konten(club, authenticatedUser.get().orElse(null))));
    }
}
