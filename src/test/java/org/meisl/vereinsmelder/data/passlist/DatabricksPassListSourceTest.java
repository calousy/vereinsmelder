package org.meisl.vereinsmelder.data.passlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DatabricksPassListSourceTest {

    HttpServer server;
    final Deque<String> responses = new ArrayDeque<>(List.of());
    String requestBody;
    String requestPath;
    int status = 200;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestPath = exchange.getRequestURI().getRawPath();
            if (exchange.getRequestMethod().equals("POST")) {
                requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            }
            byte[] body = responses.pop().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    DatabricksPassListSource source(String table) {
        return new DatabricksPassListSource("http://127.0.0.1:" + server.getAddress().getPort(), "w1", "t", table);
    }

    static String done(int total) {
        return """
                {"statement_id":"s1","status":{"state":"SUCCEEDED"},"manifest":{"total_row_count":%d},
                 "result":{"data_array":[["Sepp","Maier"," 20/1 ","SV Mehring","05.10.2023 - 06.10.2033"]]}}""".formatted(total);
    }

    @Test
    void waitsForTheWarehouseAndReadsOnlyTheNeededColumns() {
        responses.add("{\"statement_id\":\"s1\",\"status\":{\"state\":\"PENDING\"}}");
        responses.add(done(1));
        assertThat(source("a.b.c").load()).containsExactly(new PassListEntry("Sepp", "Maier", "20/1", "SV Mehring",
                LocalDate.of(2033, 10, 6)));
        assertThat(requestBody).contains("SELECT Vorname, Nachname, Passnummer, Verein, `Pass gültig` FROM a.b.c");
    }

    @Test
    void anUnreadableValidityDoesNotStopTheImport() {
        for (String text : List.of("", "unbekannt", "05.10.2023 - 31.02.2033")) {
            responses.add(done(1).replace("05.10.2023 - 06.10.2033", text));
            assertThat(source("a.b.c").load()).extracting(PassListEntry::validUntil).containsOnlyNulls();
        }
        responses.add(done(1).replace("05.10.2023 - ", ""));
        assertThat(source("a.b.c").load().getFirst().validUntil()).isEqualTo(LocalDate.of(2033, 10, 6));
    }

    @Test
    void refusesIncompleteFailedAndRejectedAnswers() {
        responses.add(done(2));
        assertThatThrownBy(() -> source("a.b.c").load()).hasMessageContaining("unvollständig");
        responses.add("{\"status\":{\"state\":\"FAILED\"}}");
        assertThatThrownBy(() -> source("a.b.c").load()).hasMessageContaining("FAILED");
    }

    void assertRefused(int status, String body, String... hints) {
        this.status = status;
        responses.add(body);
        assertThatThrownBy(() -> source("a.b.c").load()).isInstanceOf(PassListException.class)
                .hasMessageContainingAll(hints);
    }

    @Test
    void namesTheSettingThatIsWrong() {
        assertRefused(404, "{\"error_code\":\"NOT_FOUND\"}", "DATABRICKS_WAREHOUSE_ID", "Workspace");
        assertRefused(400, "{\"message\":\"abc is not a valid endpoint id.\"}", "DATABRICKS_WAREHOUSE_ID");
        assertRefused(401, "", "DATABRICKS_TOKEN");
        assertRefused(403, "<html>", "DATABRICKS_TOKEN", "Recht");
        assertRefused(500, "", "500");
        String failed = "{\"status\":{\"state\":\"FAILED\",\"error\":{\"message\":\"[%s] x\"}}}";
        assertRefused(200, failed.formatted("TABLE_OR_VIEW_NOT_FOUND"), "DATABRICKS_PASS_TABLE", "a.b.c");
        assertRefused(200, failed.formatted("UNRESOLVED_COLUMN.WITH_SUGGESTION"), "Spalte", "a.b.c");
        assertRefused(200, failed.formatted("INSUFFICIENT_PERMISSIONS"), "Leserecht", "a.b.c");
    }

    @Test
    void hostMayEndWithSlashesAndAWrongOneIsNamed() {
        String host = "http://127.0.0.1:" + server.getAddress().getPort();
        responses.add(done(1));
        assertThat(new DatabricksPassListSource(" " + host + "// ", " w1 ", " t ", " a.b.c ").load()).hasSize(1);
        assertThat(requestPath).isEqualTo("/api/2.0/sql/statements");
        for (String wrong : List.of("http://127.0.0.1:1", "kein host")) {
            assertThatThrownBy(() -> new DatabricksPassListSource(wrong, "w1", "t", "a.b.c").load())
                    .isInstanceOf(PassListException.class).hasMessageContaining("DATABRICKS_HOST");
        }
    }

    @Test
    void refusesOddTableNamesAndMissingConfiguration() {
        assertThatThrownBy(() -> source("a.b.c; DROP TABLE x").load()).isInstanceOf(PassListException.class);
        assertThat(new DatabricksPassListSource("", "", "", "a.b.c").isConfigured()).isFalse();
    }
}
