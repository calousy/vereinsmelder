package org.meisl.vereinsmelder.views.competition;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridSortOrder;
import com.vaadin.flow.component.grid.GridVariant;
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
                            CompetitionService competitionService, VenueService venueService) {
        this.competitionService = competitionService;
        this.venueService = venueService;

        grid = new Grid<>();
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_COMPACT);
        grid.addItemClickListener(listener -> {
            if (listener.getColumn() == editColumn) {
                return;
            }
            grid.getUI().ifPresent(ui -> ui.navigate(CompetitionView.class, listener.getItem().getId().toString()));
        });
        Grid.Column<Competition> dateColumn = grid.addColumn(competition ->
                        competition.getDate() == null ? "" : GermanDates.DATE.format(competition.getDate())).setHeader("Datum")
                .setAutoWidth(true).setResizable(true).setKey("date").setSortable(true);
        grid.addColumn(Competition::getName).setHeader("Name").setAutoWidth(true).setResizable(true);
        grid.addColumn(Competition::getCategory).setHeader("Kategorie").setAutoWidth(true)
                .setFlexGrow(0).setResizable(true);
        grid.addColumn(competition -> competition.getVenue() == null ? "" : competition.getVenue().getName())
                .setHeader("Ort").setAutoWidth(true).setResizable(true);
        grid.addColumn(competition -> competition.getRegistrationEnd() == null ? ""
                        : GermanDates.DATE_TIME.format(competition.getRegistrationEnd()))
                .setHeader("Meldefrist").setAutoWidth(true).setResizable(true);
        grid.addColumn(comp -> comp.getTeams().stream()
                        .filter(Team::isEnabled).count())
                .setHeader("Gemeldete Mannschaften").setAutoWidth(true).setFlexGrow(0);

        grid.sort(List.of(new GridSortOrder<>(dateColumn, SortDirection.ASCENDING)));

        CallbackDataProvider<Competition, CompetitionFilter> dataProvider = DataProvider.fromFilteringCallbacks(query ->
                        competitionService.list(query.getFilter().orElse(new CompetitionFilter()),
                                VaadinSpringDataHelpers.toSpringPageRequest(query)).get()
                , query -> competitionService.count(query.getFilter().orElse(new CompetitionFilter())));
        filteredData = dataProvider.withConfigurableFilter();

        if (authenticatedUser.isAdmin()) {
            editColumn = grid.addComponentColumn(competition -> {
                Button button = new Button(VaadinIcon.EDIT.create());
                button.addThemeVariants(ButtonVariant.LUMO_SMALL);
                button.addClickListener(listener -> editCompetition(competition));
                return button;
            });

            Button addButton = new Button(VaadinIcon.PLUS.create());
            addButton.addClickListener(listener -> editCompetition(new Competition()));
            Checkbox showPastCompetitionsCheckbox = new Checkbox("Vergangene Wettbewerbe anzeigen");
            showPastCompetitionsCheckbox.addValueChangeListener(listener -> {
                filteredData.setFilter(new CompetitionFilter(listener.getValue()));
            });
            HorizontalLayout actionLayout = new HorizontalLayout(addButton, showPastCompetitionsCheckbox);
            actionLayout.setAlignItems(Alignment.CENTER);
            add(actionLayout);
        }
        add(grid);

        grid.setItems(filteredData);
    }

    private void editCompetition(Competition competition) {
        new EditCompetitionDialog(competition, venueService.list(), changed -> {
            competitionService.update(changed);
            grid.getDataProvider().refreshAll();
        }).open();
    }

}
