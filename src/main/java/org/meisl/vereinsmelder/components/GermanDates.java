package org.meisl.vereinsmelder.components;

import com.vaadin.flow.component.datepicker.DatePicker;
import java.text.DateFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** German dates, whatever language the server or the browser speaks. */
public final class GermanDates {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");

    private GermanDates() {
    }

    public static DatePicker.DatePickerI18n calendar() {
        DateFormatSymbols german = DateFormatSymbols.getInstance(Locale.GERMANY);
        return new DatePicker.DatePickerI18n()
                .setMonthNames(List.of(german.getMonths()).subList(0, 12))
                .setWeekdays(List.of(german.getWeekdays()).subList(1, 8))
                .setWeekdaysShort(List.of("So", "Mo", "Di", "Mi", "Do", "Fr", "Sa"))
                .setFirstDayOfWeek(1)
                .setDateFormat("dd.MM.yyyy")
                .setToday("Heute")
                .setCancel("Abbrechen")
                .setBadInputErrorMessage("Bitte ein Datum wie 17.01.2027 eingeben.");
    }
}
