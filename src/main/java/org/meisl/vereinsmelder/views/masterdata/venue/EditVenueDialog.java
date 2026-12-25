package org.meisl.vereinsmelder.views.masterdata.venue;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.binder.Setter;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.function.ValueProvider;
import org.meisl.vereinsmelder.data.entity.Venue;

/** Edits a venue. Stays open until the entries are valid. */
public class EditVenueDialog extends Dialog {

    private final Venue venue;
    private final SerializableConsumer<Venue> onSave;
    private final Binder<Venue> binder = new Binder<>();
    private final FormLayout form = new FormLayout();

    public EditVenueDialog(Venue venue, SerializableConsumer<Venue> onSave) {
        super(venue.getId() == null ? "Ort erstellen" : "Ort bearbeiten");
        this.venue = venue;
        this.onSave = onSave;

        TextField name = new TextField("Name");
        name.setPlaceholder("z. B. Stockhalle Mehring");
        name.setMaxLength(255);
        binder.forField(name).withConverter(String::strip, text -> text == null ? "" : text)
                .asRequired("Bitte einen Namen eingeben.").bind(Venue::getName, Venue::setName);
        form.add(name, 2);
        addField("Straße", 255, Venue::getStreet, Venue::setStreet);
        addField("Hausnummer", 10, Venue::getStreetNumber, Venue::setStreetNumber);
        addField("PLZ", 10, Venue::getZip, Venue::setZip);
        addField("Ortschaft", 255, Venue::getToponym, Venue::setToponym);
        addField("Zusatz", 255, Venue::getAddition, Venue::setAddition);
        add(form);
        binder.readBean(venue);

        Button save = new Button("Speichern", event -> save());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(new Button("Abbrechen", event -> close()), save);
        setWidth("min(40rem, 95vw)");
        name.focus();
    }

    private void addField(String label, int maxLength, ValueProvider<Venue, String> getter,
                          Setter<Venue, String> setter) {
        TextField field = new TextField(label);
        field.setMaxLength(maxLength);
        binder.forField(field).withConverter(String::strip, text -> text)
                .withNullRepresentation("").bind(getter, setter);
        form.add(field);
    }

    void save() {
        if (binder.writeBeanIfValid(venue)) {
            onSave.accept(venue);
            close();
        }
    }
}
