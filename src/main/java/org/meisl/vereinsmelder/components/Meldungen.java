package org.meisl.vereinsmelder.components;

import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import org.meisl.vereinsmelder.data.passlist.PassListException;
import org.meisl.vereinsmelder.data.service.exception.MeldungException;

/** Runs an action and shows the user why it was refused, if it was. */
public final class Meldungen {

    private Meldungen() {
    }

    /** Returns whether the action went through. */
    public static boolean versuchen(Runnable action) {
        try {
            action.run();
            return true;
        } catch (MeldungException | PassListException e) {
            fehler(e.getMessage());
            return false;
        }
    }

    public static void fehler(String message) {
        Notification.show(message, 10000, Notification.Position.MIDDLE)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    public static void erfolg(String message) {
        Notification.show(message, 4000, Notification.Position.BOTTOM_START)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }
}
