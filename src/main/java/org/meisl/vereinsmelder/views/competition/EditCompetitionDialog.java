package org.meisl.vereinsmelder.views.competition;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.datetimepicker.DateTimePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.function.SerializableConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.meisl.vereinsmelder.components.GermanDates;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.CompetitionCategory;
import org.meisl.vereinsmelder.data.entity.Venue;

/** Edits a competition. Stays open, and leaves the competition alone, until all entries are valid. */
public class EditCompetitionDialog extends Dialog {

    private final Competition competition;
    private final SerializableConsumer<Competition> onSave;
    private final Binder<Competition> binder = new Binder<>();

    public EditCompetitionDialog(Competition competition, List<Venue> venues,
                                 SerializableConsumer<Competition> onSave) {
        super(competition.getId() == null ? "Wettbewerb erstellen" : "Wettbewerb bearbeiten");
        this.competition = competition;
        this.onSave = onSave;

        TextField name = new TextField("Name");
        DatePicker date = new DatePicker("Datum");
        date.setI18n(GermanDates.calendar());

        Select<String> category = new Select<>();
        category.setLabel("Kategorie");
        List<String> categories = new ArrayList<>(CompetitionCategory.getAllCategories().stream()
                .map(CompetitionCategory::getName).toList());
        String current = competition.getCategory();
        if (current != null && !categories.contains(current)) {
            categories.add(current);
        }
        category.setItems(categories);

        ComboBox<Venue> venue = new ComboBox<>("Ort");
        venue.setItems(venues);
        venue.setItemLabelGenerator(Venue::getDescription);
        venue.setClearButtonVisible(true);
        if (venues.isEmpty()) {
            venue.setHelperText("Orte legen Sie unter Stammdaten > Orte an.");
        }

        DateTimePicker registrationEnd = new DateTimePicker("Meldefrist");
        registrationEnd.setLocale(Locale.GERMANY);
        registrationEnd.setDatePickerI18n(GermanDates.calendar());
        registrationEnd.setI18n(new DateTimePicker.DateTimePickerI18n()
                .setBadInputErrorMessage("Bitte Datum und Uhrzeit wie 10.01.2027 und 18:00 eingeben.")
                .setIncompleteInputErrorMessage("Bitte Datum und Uhrzeit eingeben."));

        FormLayout form = new FormLayout();
        form.add(name, 2);
        form.add(date, category);
        form.add(venue, 2);
        form.add(registrationEnd, 2);
        add(form);

        binder.forField(name).withNullRepresentation("").bind(Competition::getName, Competition::setName);
        binder.bind(date, Competition::getDate, Competition::setDate);
        binder.bind(category, Competition::getCategory, Competition::setCategory);
        binder.bind(venue, Competition::getVenue, Competition::setVenue);
        binder.bind(registrationEnd, Competition::getRegistrationEnd, Competition::setRegistrationEnd);
        binder.readBean(competition);

        Button save = new Button("Speichern", event -> save());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(new Button("Abbrechen", event -> close()), save);
        setWidth("min(40rem, 95vw)");
    }

    void save() {
        if (binder.writeBeanIfValid(competition)) {
            onSave.accept(competition);
            close();
        }
    }
}
