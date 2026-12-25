package org.meisl.vereinsmelder.data.passlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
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
    int status = 200;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/2.0/sql/statements", exchange -> {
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
                 "result":{"data_array":[["Sepp","Maier"," 20/1 ","SV Mehring"]]}}""".formatted(total);
    }

    @Test
    void waitsForTheWarehouseAndReadsOnlyTheNeededColumns() {
        responses.add("{\"statement_id\":\"s1\",\"status\":{\"state\":\"PENDING\"}}");
        responses.add(done(1));
        assertThat(source("a.b.c").load()).containsExactly(new PassListEntry("Sepp", "Maier", "20/1", "SV Mehring"));
        assertThat(requestBody).contains("SELECT Vorname, Nachname, Passnummer, Verein FROM a.b.c");
    }

    @Test
    void refusesIncompleteFailedAndRejectedAnswers() {
        responses.add(done(2));
        assertThatThrownBy(() -> source("a.b.c").load()).hasMessageContaining("unvollständig");
        responses.add("{\"status\":{\"state\":\"FAILED\"}}");
        assertThatThrownBy(() -> source("a.b.c").load()).hasMessageContaining("FAILED");
        status = 403;
        responses.add("{}");
        assertThatThrownBy(() -> source("a.b.c").load()).hasMessageContaining("403");
    }

    @Test
    void refusesOddTableNamesAndMissingConfiguration() {
        assertThatThrownBy(() -> source("a.b.c; DROP TABLE x").load()).isInstanceOf(PassListException.class);
        assertThat(new DatabricksPassListSource("", "", "", "a.b.c").isConfigured()).isFalse();
    }
}
