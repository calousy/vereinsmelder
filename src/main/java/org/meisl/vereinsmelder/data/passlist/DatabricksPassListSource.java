package org.meisl.vereinsmelder.data.passlist;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Reads the pass list through the Databricks SQL Statement Execution API. */
@Component
public class DatabricksPassListSource implements PassListSource {

    private static final Logger LOG = LoggerFactory.getLogger(DatabricksPassListSource.class);
    private static final int MAX_POLLS = 60;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private final String host;
    private final String warehouseId;
    private final String token;
    private final String table;
    private final JsonMapper json = JsonMapper.builder().build();

    public DatabricksPassListSource(@Value("${app.pass-list.host:}") String host,
                                    @Value("${app.pass-list.warehouse-id:}") String warehouseId,
                                    @Value("${app.pass-list.token:}") String token,
                                    @Value("${app.pass-list.table:}") String table) {
        String address = host.strip().replaceAll("/+$", "");
        this.host = address.contains("://") || address.isEmpty() ? address : "https://" + address;
        this.warehouseId = warehouseId.strip();
        this.token = token.strip();
        this.table = table.strip();
    }

    @Override
    public boolean isConfigured() {
        return !host.isBlank() && !warehouseId.isBlank() && !token.isBlank() && !table.isBlank();
    }

    @Override
    public List<PassListEntry> load() {
        if (!isConfigured()) {
            throw new PassListException("Der Zugang zur Passliste ist nicht eingerichtet.");
        }
        if (!table.matches("\\w+\\.\\w+\\.\\w+")) {
            throw new PassListException("DATABRICKS_PASS_TABLE muss die Form katalog.schema.tabelle haben.");
        }
        String body = json.writeValueAsString(Map.of(
                "warehouse_id", warehouseId,
                "statement", "SELECT Vorname, Nachname, Passnummer, Verein, `Pass gültig` FROM " + table,
                "wait_timeout", "30s"));
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()) {
            JsonNode response = send(client, request("/api/2.0/sql/statements")
                    .POST(HttpRequest.BodyPublishers.ofString(body)));
            String id = response.path("statement_id").asString("");
            for (int i = 0; i < MAX_POLLS && isRunning(response); i++) {
                Thread.sleep(1000);
                response = send(client, request("/api/2.0/sql/statements/" + id));
            }
            return parse(response);
        } catch (IOException | IllegalArgumentException e) {
            LOG.warn("Databricks is not reachable", e);
            throw new PassListException("Databricks ist nicht erreichbar. Bitte DATABRICKS_HOST prüfen.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PassListException("Das Laden der Passliste wurde abgebrochen.", e);
        }
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(host + path)).timeout(Duration.ofSeconds(60))
                .header("Authorization", "Bearer " + token).header("Content-Type", "application/json");
    }

    private JsonNode send(HttpClient client, HttpRequest.Builder request) throws IOException, InterruptedException {
        HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            LOG.warn("Databricks answered HTTP {}: {}", response.statusCode(), response.body());
            throw new PassListException(switch (response.statusCode()) {
                case 400, 404 -> "Databricks kennt dieses SQL-Warehouse nicht. Bitte DATABRICKS_WAREHOUSE_ID prüfen: "
                        + "Gemeint ist die ID des SQL-Warehouse, nicht die Nummer des Workspace.";
                case 401 -> "Databricks nimmt das Token nicht an. Bitte DATABRICKS_TOKEN prüfen, vielleicht ist es "
                        + "abgelaufen.";
                case 403 -> "Databricks verweigert den Zugriff. Bitte DATABRICKS_TOKEN prüfen: Es ist ungültig, oder "
                        + "ihm fehlt das Recht, das SQL-Warehouse zu benutzen.";
                default -> "Databricks hat die Anfrage abgelehnt (HTTP " + response.statusCode() + ").";
            });
        }
        return json.readTree(response.body());
    }

    private static boolean isRunning(JsonNode response) {
        String state = state(response);
        return state.equals("PENDING") || state.equals("RUNNING");
    }

    private static String state(JsonNode response) {
        return response.path("status").path("state").asString("");
    }

    private List<PassListEntry> parse(JsonNode response) {
        if (!state(response).equals("SUCCEEDED")) {
            throw new PassListException(failure(response));
        }
        List<PassListEntry> entries = new ArrayList<>();
        for (JsonNode row : response.path("result").path("data_array")) {
            entries.add(new PassListEntry(text(row, 0), text(row, 1), text(row, 2), text(row, 3),
                    validUntil(text(row, 4))));
        }
        if (entries.size() != response.path("manifest").path("total_row_count").asInt(-1)) {
            throw new PassListException("Die Passliste kam unvollständig an.");
        }
        return entries;
    }

    private String failure(JsonNode response) {
        if (isRunning(response)) {
            return "Databricks hat zu lange gebraucht. Bitte versuchen Sie es noch einmal.";
        }
        String detail = response.path("status").path("error").path("message").asString("");
        LOG.warn("The pass list query failed ({}): {}", state(response), detail);
        if (detail.contains("TABLE_OR_VIEW_NOT_FOUND")) {
            return "Die Tabelle " + table + " gibt es nicht. Bitte DATABRICKS_PASS_TABLE prüfen.";
        }
        if (detail.contains("UNRESOLVED_COLUMN")) {
            return "In der Tabelle " + table + " fehlt eine Spalte. Nötig sind Vorname, Nachname, Passnummer, "
                    + "Verein und Pass gültig.";
        }
        if (detail.contains("INSUFFICIENT_PERMISSIONS")) {
            return "Dem Token fehlt das Leserecht auf die Tabelle " + table + ".";
        }
        return "Die Abfrage der Passliste ist fehlgeschlagen (" + state(response) + ").";
    }

    /** The list holds a period like "05.10.2023 - 06.10.2033"; its end counts. */
    private static LocalDate validUntil(String period) {
        try {
            return LocalDate.parse(period.substring(period.lastIndexOf(' ') + 1), DATE);
        } catch (DateTimeParseException e) {
            LOG.warn("Unreadable pass validity: \"{}\"", period);
            return null;
        }
    }

    private static String text(JsonNode row, int column) {
        return row.path(column).asString("").strip();
    }
}
