package org.meisl.vereinsmelder.data.passlist;

import java.time.LocalDate;

/** @param validUntil null if the list has no readable date */
public record PassListEntry(String firstname, String lastname, String passNumber, String clubName,
                            LocalDate validUntil) {
}
