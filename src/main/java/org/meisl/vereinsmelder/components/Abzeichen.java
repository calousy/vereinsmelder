package org.meisl.vereinsmelder.components;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;

/** Coloured labels for a state, the same on every page. */
public final class Abzeichen {

    private Abzeichen() {
    }

    /** Whether teams can be registered for a competition. */
    public static Badge meldung(boolean open) {
        return open ? gut("offen") : neutral("geschlossen");
    }

    /** The line-up card of a team. */
    public static Badge startkarte(int players) {
        return players == 0 ? warnung("fehlt") : gut(players + " Spieler");
    }

    public static Badge gut(String text) {
        return badge(text, BadgeVariant.SUCCESS);
    }

    public static Badge warnung(String text) {
        return badge(text, BadgeVariant.WARNING);
    }

    public static Badge neutral(String text) {
        Badge badge = new Badge(text);
        badge.addClassName("neutral");
        return badge;
    }

    private static Badge badge(String text, BadgeVariant variant) {
        Badge badge = new Badge(text);
        badge.addThemeVariants(variant);
        return badge;
    }
}
