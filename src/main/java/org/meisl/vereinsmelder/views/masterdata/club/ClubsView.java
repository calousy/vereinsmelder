package org.meisl.vereinsmelder.views.masterdata.club;

import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import org.meisl.vereinsmelder.components.Meldungen;
import org.meisl.vereinsmelder.components.PlayersPanel;
import org.meisl.vereinsmelder.data.passlist.PassListImportService;
import org.meisl.vereinsmelder.data.service.PlayerService;
import org.meisl.vereinsmelder.security.AuthenticatedUser;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.provider.CallbackDataProvider;
import com.vaadin.flow.data.provider.DataProvider;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.entity.User;
import org.meisl.vereinsmelder.data.service.ClubService;
import org.meisl.vereinsmelder.views.MainLayout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import jakarta.annotation.security.RolesAllowed;

import java.util.HashSet;
import java.util.Set;

@PageTitle("Stammdaten - Vereine")
@Route(value = "stammdaten/vereine", layout = MainLayout.class)
@RolesAllowed("ADMIN")
public class ClubsView extends VerticalLayout {

    private final Grid<Club> grid;
    private final ClubService clubService;

    public ClubsView(@Autowired ClubService clubService, PlayerService playerService,
                     PassListImportService importService, AuthenticatedUser authenticatedUser) {
        this.clubService = clubService;

        grid = new Grid<>();
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.addColumn(Club::getName).setHeader("Name");
        grid.addComponentColumn(club -> {
                    Set<User> managers = club.getManagers() == null ? new HashSet<>() : club.getManagers();
                    String join = String.join("; ", managers.stream().map(User::getName).toList());
                    return new Text(join);
                })
                .setHeader("Managers");
        grid.addComponentColumn(club -> {
            Button button = new Button("Spieler", event -> {
                Dialog dialog = new Dialog("Spieler: " + club.getName());
                dialog.setWidth("min(60rem, 95vw)");
                dialog.add(new PlayersPanel(club, playerService, authenticatedUser));
                dialog.getFooter().add(new Button("Schließen", close -> dialog.close()));
                dialog.open();
            });
            button.addThemeVariants(ButtonVariant.LUMO_SMALL);
            return button;
        }).setFlexGrow(0).setAutoWidth(true);
        grid.addComponentColumn(club -> {
            Button button = new Button(VaadinIcon.EDIT.create());
            button.addThemeVariants(ButtonVariant.LUMO_SMALL);
            button.addClickListener(listener -> editClub(club));
            return button;
        }).setFlexGrow(0).setAutoWidth(true);
        grid.addComponentColumn(club -> {
            Button button = new Button(VaadinIcon.TRASH.create());
            button.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
            return button;
        }).setFlexGrow(0).setAutoWidth(true);

        CallbackDataProvider<Club, Void> objectVoidCallbackDataProvider =
                DataProvider.fromCallbacks(query -> clubService.list(PageRequest.of(query.getPage(),
                                query.getPageSize())).get(),
                        query -> clubService.count());
        grid.setItems(objectVoidCallbackDataProvider);

        Button addButton = new Button(VaadinIcon.PLUS.create());
        addButton.addClickListener(event -> editClub(new Club()));

        Button importButton = new Button("Spieler aus Passliste übernehmen", VaadinIcon.REFRESH.create());
        importButton.setDisableOnClick(true);
        importButton.addClickListener(event -> {
            Meldungen.versuchen(() -> showResult(importService.importieren(authenticatedUser.get().orElse(null))));
            importButton.setEnabled(true);
        });
        HorizontalLayout actions = new HorizontalLayout(addButton, importButton);
        actions.setAlignItems(Alignment.CENTER);
        if (!importService.isConfigured()) {
            importButton.setEnabled(false);
            actions.add(new Span("Der Zugang zu Databricks ist nicht eingerichtet."));
        }

        add(actions, grid);
    }

    private void showResult(PassListImportService.ImportResult result) {
        Dialog dialog = new Dialog("Passliste übernommen");
        dialog.add(new Paragraph(result.imported() + " Spieler übernommen, " + result.hidden() + " ausgeblendet."));
        if (result.skipped() > 0) {
            dialog.add(new Paragraph(result.skipped() + " Zeilen ohne Name oder Passnummer übersprungen."));
        }
        if (!result.unknownClubs().isEmpty()) {
            dialog.add(new Paragraph("Diese Vereine gibt es in der App nicht. Legen Sie sie an oder tragen Sie den "
                    + "Namen beim passenden Verein unter „Name in der Passliste“ ein:"));
            UnorderedList list = new UnorderedList();
            result.unknownClubs().forEach((name, count) -> list.add(new ListItem(name + " (" + count + " Spieler)")));
            dialog.add(list);
        }
        dialog.getFooter().add(new Button("Schließen", event -> dialog.close()));
        dialog.open();
    }

    private void editClub(Club club) {
        EditClubDialog editClubDialog = new EditClubDialog(club);
        editClubDialog.addConfirmListener(confirmEvent -> {
           clubService.update(editClubDialog.getClub());
           grid.getDataProvider().refreshAll();
        });
        editClubDialog.open();
    }
}
