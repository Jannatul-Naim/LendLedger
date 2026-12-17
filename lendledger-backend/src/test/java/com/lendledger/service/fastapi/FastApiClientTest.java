package com.lendledger.service.fastapi;

import com.lendledger.dto.fastapi.SettleUpRequest;
import com.lendledger.dto.group.SettleUpResponse;
import com.lendledger.exception.ApiException;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.ExternalServiceException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Talks to a tiny fake "Python service" (the JDK's built-in HTTP server), so we test the
 * real HTTP call, the secret header and the error handling - without Python.
 */
class FastApiClientTest {

    private static final String KEY = "test-key";
    private HttpServer server;

    private static final SettleUpRequest REQUEST = new SettleUpRequest(
            List.of(new SettleUpRequest.Member(1L, "Rahim"), new SettleUpRequest.Member(2L, "Karim")),
            List.of(new SettleUpRequest.Expense(1L, 1L, new BigDecimal("100"),
                    List.of(new SettleUpRequest.Share(1L, new BigDecimal("50")),
                            new SettleUpRequest.Share(2L, new BigDecimal("50"))))),
            List.of());

    @AfterEach
    void stop() {
        if (server != null) server.stop(0);
    }

    /** Start a fake service that answers every request with this status and body. */
    private FastApiClient clientFor(int status, String body, AtomicReference<String> seenKey) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            seenKey.set(exchange.getRequestHeaders().getFirst("X-Internal-Key"));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
        String url = "http://127.0.0.1:" + server.getAddress().getPort();
        return new FastApiClient(RestClient.builder(), url, KEY, 2000);
    }

    @Test
    void readsTheAnswerAndSendsTheSecretKey() throws IOException {
        AtomicReference<String> key = new AtomicReference<>();
        FastApiClient client = clientFor(200, """
                {"totalExpenses":"100.00",
                 "balances":[{"userId":1,"name":"Rahim","paid":"100.00","share":"50.00","settlementsSent":"0.00",
                              "settlementsReceived":"0.00","net":"50.00"}],
                 "transfers":[{"fromUserId":2,"fromName":"Karim","toUserId":1,"toName":"Rahim","amount":"50.00"}]}
                """, key);

        SettleUpResponse response = client.settleUp(REQUEST);

        assertEquals(KEY, key.get());
        assertEquals(new BigDecimal("100.00"), response.totalExpenses());   // "100.00" (string) -> BigDecimal
        assertEquals("Karim", response.transfers().get(0).fromName());
        assertEquals(new BigDecimal("50.00"), response.transfers().get(0).amount());
    }

    @Test
    void invalidDataBecomesA400() throws IOException {
        FastApiClient client = clientFor(422, "{\"detail\":\"shares do not add up\"}", new AtomicReference<>());
        ApiException ex = assertThrows(BusinessRuleException.class, () -> client.settleUp(REQUEST));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void wrongKeyBecomesA503() throws IOException {
        FastApiClient client = clientFor(401, "{\"detail\":\"bad key\"}", new AtomicReference<>());
        ApiException ex = assertThrows(ExternalServiceException.class, () -> client.settleUp(REQUEST));
        assertTrue(ex.getMessage().contains("401"));
    }

    @Test
    void serviceNotRunningBecomesA503WithAClearMessage() throws IOException {
        int freePort;
        try (ServerSocket socket = new ServerSocket(0)) {
            freePort = socket.getLocalPort();   // nothing listens here after the socket is closed
        }
        FastApiClient client = new FastApiClient(RestClient.builder(), "http://127.0.0.1:" + freePort, KEY, 2000);

        ApiException ex = assertThrows(ExternalServiceException.class, () -> client.settleUp(REQUEST));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
        assertTrue(ex.getMessage().contains("not running"));
    }
}
