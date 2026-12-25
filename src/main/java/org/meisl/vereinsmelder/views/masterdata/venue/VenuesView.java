package org.meisl.vereinsmelder.views.masterdata.venue;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.meisl.vereinsmelder.data.entity.Venue;
import org.meisl.vereinsmelder.data.service.VenueService;
import org.meisl.vereinsmelder.views.MainLayout;

@PageTitle("Stammdaten - Orte")
@Route(value = "stammdaten/orte", layout = MainLayout.class)
@RolesAllowed("ADMIN")
public class VenuesView extends VerticalLayout {

    private final Grid<Venue> grid = new Grid<>();
    private final VenueService venueService;

    public VenuesView(VenueService venueService) {
        this.venueService = venueService;

        grid.setEmptyStateText("Noch kein Ort angelegt.");
        grid.addColumn(Venue::getName).setHeader("Name");
        grid.addColumn(Venue::getAddress).setHeader("Adresse");
        grid.addComponentColumn(venue -> {
            Button button = new Button(VaadinIcon.EDIT.create(), event -> edit(venue));
            button.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            button.setAriaLabel(venue.getName() + " bearbeiten");
            return button;
        }).setFlexGrow(0).setAutoWidth(true);

        Button addButton = new Button("Ort anlegen", VaadinIcon.PLUS.create(), event -> edit(new Venue()));
        addButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        setSizeFull();
        add(addButton, grid);
        expand(grid);
        refresh();
    }

    private void refresh() {
        grid.setItems(venueService.list());
    }

    private void edit(Venue venue) {
        new EditVenueDialog(venue, changed -> {
            venueService.save(changed);
            refresh();
        }).open();
    }
}
