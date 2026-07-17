package org.meisl.vereinsmelder.components;

import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.service.ClubService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Optional;
import java.util.Set;

public class ClubSelectionDialog extends ConfirmDialog {

    private final MultiSelectComboBox<Club> select;

    public ClubSelectionDialog(ClubService clubService) {

        setHeader("Verein auswählen");

        select = new MultiSelectComboBox<>();
        select.setWidthFull();
        select.setItemsWithFilterConverter(query -> {
            String filterValue = query.getFilter().orElse("");
            return clubService.findByContainsName(filterValue, PageRequest.of(query.getPage(), query.getPageSize(), Sort.by("name"))).stream();
        }, textFilter -> {
            if ((textFilter == null) || textFilter.isEmpty()) {
                return null;
            }
            try {
                return textFilter;
            } catch (Exception e) {
                return null;
            }
        });

        setCancelable(true);
        setText(select);
    }

    public Optional<Set<Club>> getSelection() {
        return select.getOptionalValue();
    }
}
