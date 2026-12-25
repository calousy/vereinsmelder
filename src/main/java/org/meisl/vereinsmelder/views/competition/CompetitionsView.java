package org.meisl.vereinsmelder.views.competition;

import java.util.Objects;
import org.meisl.vereinsmelder.data.service.MelderService;
import org.meisl.vereinsmelder.components.Abzeichen;
import com.vaadin.flow.data.renderer.LitRenderer;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridSortOrder;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.provider.CallbackDataProvider;
import com.vaadin.flow.data.provider.ConfigurableFilterDataProvider;
import com.vaadin.flow.data.provider.DataProvider;
import com.vaadin.flow.data.provider.SortDirection;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;

import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.spring.data.VaadinSpringDataHelpers;
import org.meisl.vereinsmelder.components.GermanDates;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.filter.CompetitionFilter;
import org.meisl.vereinsmelder.data.service.CompetitionService;
import org.meisl.vereinsmelder.data.service.VenueService;
import org.meisl.vereinsmelder.security.AuthenticatedUser;
import org.meisl.vereinsmelder.views.MainLayout;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

@PageTitle("Wettbewerbe")
@Route(value = "wettbewerbe", layout = MainLayout.class)
@RouteAlias(value = "", layout = MainLayout.class)
@AnonymousAllowed
public class CompetitionsView extends VerticalLayout {

    private final CompetitionService competitionService;
    private final VenueService venueService;
    private final Grid<Competition> grid;
    private final ConfigurableFilterDataProvider<Competition, Void, CompetitionFilter> filteredData;
    private Grid.Column<Competition> editColumn;


    public CompetitionsView(@Autowired AuthenticatedUser authenticatedUser,
                            CompetitionService competitionService, VenueService venueService,
                            MelderService melderService) {
        this.competitionService = competitionService;
        this.venueService = venueService;

        grid = new Grid<>();
        grid.addClassName("anklickbar");
        grid.setEmptyStateText("Zurzeit ist kein Wettbewerb geplant.");
        grid.addItemClickListener(listener -> {
            if (listener.getColumn() == editColumn) {
                return;
            }
            grid.getUI().ifPresent(ui -> ui.navigate(CompetitionView.class, listener.getItem().getId().toString()));
        });
        Grid.Column<Competition> dateColumn = grid.addColumn(competition ->
                        competition.getDate() == null ? "" : GermanDates.DATE.format(competition.getDate())).setHeader("Datum")
                .setAutoWidth(true).setResizable(true).setKey("date").setSortable(true);
        grid.addColumn(LitRenderer.<Competition>of("<div class='zweizeilig'><b>${item.name}</b><span>${item.category}</span></div>")
                        .withProperty("name", competition -> Objects.toString(competition.getName(), ""))
                        .withProperty("category", competition -> Objects.toString(competition.getCategory(), "")))
                .setHeader("Wettbewerb").setAutoWidth(true).setFlexGrow(2).setResizable(true);
        grid.addColumn(competition -> competition.getVenue() == null ? "" : competition.getVenue().getName())
                .setHeader("Ort").setAutoWidth(true).setResizable(true);
        grid.addColumn(competition -> competition.getRegistrationEnd() == null ? ""
                        : GermanDates.DATE_TIME.format(competition.getRegistrationEnd()))
                .setHeader("Meldefrist").setAutoWidth(true).setResizable(true);
        grid.addComponentColumn(competition -> Abzeichen.meldung(melderService.istOffen(competition)))
                .setHeader("Meldung").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(comp -> comp.getTeams().stream()
                        .filter(Team::isEnabled).count())
                .setHeader("Mannschaften").setAutoWidth(true).setFlexGrow(0)
                .setTextAlign(ColumnTextAlign.END);

        grid.sort(List.of(new GridSortOrder<>(dateColumn, SortDirection.ASCENDING)));

        CallbackDataProvider<Competition, CompetitionFilter> dataProvider = DataProvider.fromFilteringCallbacks(query ->
                        competitionService.list(query.getFilter().orElse(new CompetitionFilter()),
                                VaadinSpringDataHelpers.toSpringPageRequest(query)).get()
                , query -> competitionService.count(query.getFilter().orElse(new CompetitionFilter())));
        filteredData = dataProvider.withConfigurableFilter();

        if (authenticatedUser.isAdmin()) {
            editColumn = grid.addComponentColumn(competition -> {
                Button button = new Button(VaadinIcon.EDIT.create());
                button.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
                button.addClickListener(listener -> editCompetition(competition));
                button.setAriaLabel(competition.getName() + " bearbeiten");
                return button;
            }).setAutoWidth(true).setFlexGrow(0);

            Button addButton = new Button("Wettbewerb anlegen", VaadinIcon.PLUS.create());
            addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            addButton.addClickListener(listener -> editCompetition(new Competition()));
            Checkbox showPastCompetitionsCheckbox = new Checkbox("Vergangene Wettbewerbe anzeigen");
            showPastCompetitionsCheckbox.addValueChangeListener(listener -> {
                filteredData.setFilter(new CompetitionFilter(listener.getValue()));
            });
            HorizontalLayout actionLayout = new HorizontalLayout(addButton, showPastCompetitionsCheckbox);
            actionLayout.setAlignItems(Alignment.CENTER);
            actionLayout.setWrap(true);
            add(actionLayout);
        }
        setSizeFull();
        add(grid);
        expand(grid);

        grid.setItems(filteredData);
    }

    private void editCompetition(Competition competition) {
        new EditCompetitionDialog(competition, venueService.list(), changed -> {
            competitionService.update(changed);
            grid.getDataProvider().refreshAll();
        }).open();
    }

}
