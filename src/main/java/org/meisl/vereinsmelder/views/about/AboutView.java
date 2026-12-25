package org.meisl.vereinsmelder.views.about;

import org.meisl.vereinsmelder.views.competition.CompetitionsView;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import org.meisl.vereinsmelder.views.MainLayout;

@PageTitle("Über")
@Route(value = "about", layout = MainLayout.class)
@AnonymousAllowed
public class AboutView extends VerticalLayout {

    public AboutView() {
        addClassNames("formular", "schmal");
        add(new H2("Vereinsmelder"),
                new Paragraph("Mannschaften für Wettbewerbe melden, Startkarten ausfüllen und drucken."),
                new Paragraph("Manager melden die Mannschaften ihres Vereins. Spieler bewerben sich um einen Platz "
                        + "auf der Startkarte, sobald ihr Verein sie bestätigt hat."),
                new RouterLink("Zu den Wettbewerben", CompetitionsView.class));
    }

}
