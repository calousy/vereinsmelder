package org.meisl.vereinsmelder.views.competition;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Section;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.Table;
import com.vaadin.flow.component.html.TableColumnGroup;
import com.vaadin.flow.component.html.TableRow;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.meisl.vereinsmelder.data.entity.Competition;
import org.meisl.vereinsmelder.data.entity.Player;
import org.meisl.vereinsmelder.data.entity.Team;
import org.meisl.vereinsmelder.data.entity.Venue;
import org.meisl.vereinsmelder.data.service.CompetitionService;
import org.meisl.vereinsmelder.data.service.LineupService;

/** All line-up cards of a competition, laid out like the paper form: three per page, declarations on the back. */
@PageTitle("Startkarten")
@Route("startkarten")
@RolesAllowed("ADMIN")
public class StartkartenView extends Div implements HasUrlParameter<String> {

    private static final int CARDS_PER_PAGE = 3;
    /** One more than the app allows, so that somebody can be added by hand. */
    private static final int ROWS = LineupService.MAX_PLAYERS + 1;

    /** Longer texts are printed smaller, on two lines if necessary. */
    private static final int LONG_TEXT = 17;

    private final CompetitionService competitionService;
    private final LineupService lineupService;

    public StartkartenView(CompetitionService competitionService, LineupService lineupService) {
        this.competitionService = competitionService;
        this.lineupService = lineupService;
        addClassName("startkarten");
    }

    @Override
    public void setParameter(BeforeEvent event, String uuid) {
        removeAll();
        Competition competition = competitionService.get(UUID.fromString(uuid)).orElseThrow();
        List<Team> teams = lineupService.teams(competition.getId());
        String missing = teams.stream().filter(team -> team.getPlayers().isEmpty()).map(Team::getName)
                .collect(Collectors.joining(", "));

        Button print = new Button("Drucken", VaadinIcon.PRINT.create(),
                click -> UI.getCurrent().getPage().executeJs("window.print()"));
        print.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Checkbox backs = new Checkbox("Rückseite mit Erklärung drucken (beidseitig, an der langen Seite wenden)", true);
        backs.addValueChangeListener(change -> setClassName("ohne-rueckseite", !change.getValue()));
        removeClassName("ohne-rueckseite");
        Div toolbar = new Div(print, backs, new Paragraph(teams.isEmpty() ? "Es ist keine Mannschaft gemeldet."
                : missing.isEmpty() ? "Alle Startkarten sind da." : "Startkarte fehlt: " + missing));
        String expired = teams.stream().flatMap(team -> team.getPlayers().stream()
                        .filter(player -> player.isPassExpiredOn(competition.getDate()))
                        .map(player -> team.getName() + ": " + player.getName() + " (" + player.getPassValidUntilText() + ")"))
                .sorted().collect(Collectors.joining("; "));
        if (!expired.isEmpty()) {
            toolbar.add(new Paragraph("Pass am Wettbewerbstag abgelaufen: " + expired));
        }
        toolbar.addClassName("startkarten-toolbar");
        add(toolbar);

        List<Team> withPlayers = teams.stream().filter(team -> !team.getPlayers().isEmpty()).toList();
        for (int i = 0; i < withPlayers.size(); i += CARDS_PER_PAGE) {
            Div front = new Div();
            Div back = new Div();
            front.addClassName("startkarten-seite");
            back.addClassNames("startkarten-seite", "rueckseite");
            withPlayers.subList(i, Math.min(i + CARDS_PER_PAGE, withPlayers.size())).forEach(team -> {
                front.add(createCard(competition, team));
                back.add(createDeclaration());
            });
            add(front, back);
        }
    }

    private static Section createCard(Competition competition, Team team) {
        String name = Stream.of(competition.getName(), competition.getCategory())
                .filter(text -> text != null && !text.isBlank()).collect(Collectors.joining(", "));
        Div title = new Div(new Span("Startkarte: "), new H2("MANNSCHAFTSSPIEL"));
        title.addClassName("startkarte-titel");
        Div startNumber = new Div("Start-Nr.");
        startNumber.addClassName("startkarte-nr");
        Div head = new Div(title, field("Datum:", competition.getDate() == null ? ""
                : DateTimeFormatter.ofPattern("dd.MM.yyyy").format(competition.getDate())),
                startNumber, field("Wettbewerb:", name), field("Ort:", place(competition.getVenue())));
        head.addClassName("startkarte-kopf");

        Div leader = new Div("Unterschrift Mannschaftsführer (in):");
        Div referee = new Div("Unterschrift Wettbewerbsleiter bzw. Schiedsrichter:");
        Div signatures = new Div(leader, referee);
        signatures.addClassName("startkarte-unterschriften");

        Section card = new Section(head, createTable(team), signatures);
        card.addClassName("startkarte");
        return card;
    }

    private static Table createTable(Team team) {
        Table table = new Table();
        TableColumnGroup widths = table.addColumnGroup();
        for (String width : new String[] {"3.5%", "13.5%", "18%", "18%", "12%", "11%", "2%", "22%"}) {
            widths.addColumn().setWidth(width);
        }
        TableRow club = table.addHeaderRow();
        club.addHeaderCell(field("Verein / Verband Mannschaftsbezeichnung", team.getName())).setColspan(6);
        gap(club);
        club.addHeaderCell("Eintragungen des Schiedsrichters").addClassName("gross");
        TableRow columns = table.addHeaderRow();
        // The app does not know who leads the team, so this is marked by hand.
        columns.addHeaderCell("C = Ma.-führer(in), E = Ersatz").setColspan(2);
        columns.addHeaderCells("Name", "Vorname", "Spielerpaß-Nr.", "gültig bis");
        gap(columns);
        columns.addHeaderCell("Strafen / Bußgelder etc.");

        List<Player> players = team.getPlayers().stream()
                .sorted(Comparator.comparing(Player::getLastname).thenComparing(Player::getFirstname)).toList();
        for (int i = 0; i < Math.max(ROWS, players.size()); i++) {
            TableRow row = table.addRow(String.valueOf(i + 1), "Spieler (in)");
            if (i < players.size()) {
                Player player = players.get(i);
                for (String text : List.of(player.getLastname(), player.getFirstname(), player.getPassNumber(),
                        player.getPassValidUntilText())) {
                    row.addDataCell(text).setClassName("lang", text.length() > LONG_TEXT);
                }
            } else {
                row.addDataCells("", "", "", "");
            }
            gap(row);
            row.addDataCell("");
        }
        return table;
    }

    private static void gap(TableRow row) {
        row.addDataCell("").addClassName("luecke");
    }

    /** A label with a dotted line, to be filled in by hand if there is no value. */
    private static Div field(String label, String value) {
        Span line = new Span(value);
        line.addClassName("linie");
        Div field = new Div(new Span(label), line);
        field.addClassName("feld");
        return field;
    }

    private static String place(Venue venue) {
        return venue == null ? "" : Stream.of(venue.getName(), venue.getToponym())
                .filter(text -> text != null && !text.isBlank()).distinct().collect(Collectors.joining(", "));
    }

    /** The back of a card, for players without their pass. */
    private static Section createDeclaration() {
        Section back = new Section(new Paragraph("ERKLÄRUNG: Der unterzeichnende Mannschaftsführer der umseitig "
                + "genannten Mannschaft versichert, dass der (die)"));
        for (int i = 0; i < 4; i++) {
            Div player = new Div(field("Spieler (in)", ""), field("geb.", ""));
            player.addClassName("erklaerung-spieler");
            back.add(player);
        }
        Div signature = new Div(new Span("Ort"), new Span("Datum"), new Span("Unterschrift"));
        signature.addClassName("erklaerung-unterschrift");
        back.add(new Paragraph("Für die oben genannte Mannschaft Startrecht hat (haben) und der (die) betreffende(n) "
                        + "Spielerpass (-pässe) oder die Bescheinigung des Landes-Eissport-Verbandes wegen"),
                field("", ""),
                new Paragraph("nicht vorgelegt werden kann (können). Falsche Angaben werden von dem zuständigen "
                        + "Sportgericht geahndet. Für jeden nicht vorgelegten Spielerpass sind laut IFI-SpO §124 "
                        + "CHF 10,- unaufgefordert an den SR zu entrichten."),
                signature);
        back.addClassNames("startkarte", "erklaerung");
        return back;
    }
}
