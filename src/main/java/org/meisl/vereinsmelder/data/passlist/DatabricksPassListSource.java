package org.meisl.vereinsmelder.data.passlist;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Reads the pass list through the Databricks SQL Statement Execution API. */
@Component
public class DatabricksPassListSource implements PassListSource {

    private static final int MAX_POLLS = 60;

    private final String host;
    private final String warehouseId;
    private final String token;
    private final String table;
    private final JsonMapper json = JsonMapper.builder().build();

    public DatabricksPassListSource(@Value("${app.pass-list.host:}") String host,
                                    @Value("${app.pass-list.warehouse-id:}") String warehouseId,
                                    @Value("${app.pass-list.token:}") String token,
                                    @Value("${app.pass-list.table:}") String table) {
        this.host = host.contains("://") || host.isBlank() ? host : "https://" + host;
        this.warehouseId = warehouseId;
        this.token = token;
        this.table = table;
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
            throw new PassListException("Ungültiger Tabellenname für die Passliste.");
        }
        String body = json.writeValueAsString(Map.of(
                "warehouse_id", warehouseId,
                "statement", "SELECT Vorname, Nachname, Passnummer, Verein FROM " + table,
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
        } catch (IOException e) {
            throw new PassListException("Databricks ist nicht erreichbar.", e);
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
            throw new PassListException("Databricks hat die Anfrage abgelehnt (HTTP " + response.statusCode() + ").");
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

    private static List<PassListEntry> parse(JsonNode response) {
        if (!state(response).equals("SUCCEEDED")) {
            throw new PassListException("Die Abfrage der Passliste ist fehlgeschlagen (" + state(response) + ").");
        }
        List<PassListEntry> entries = new ArrayList<>();
        for (JsonNode row : response.path("result").path("data_array")) {
            entries.add(new PassListEntry(text(row, 0), text(row, 1), text(row, 2), text(row, 3)));
        }
        if (entries.size() != response.path("manifest").path("total_row_count").asInt(-1)) {
            throw new PassListException("Die Passliste kam unvollständig an.");
        }
        return entries;
    }

    private static String text(JsonNode row, int column) {
        return row.path(column).asString("").strip();
    }
}
