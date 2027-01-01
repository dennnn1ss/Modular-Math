package io.github.dennnn1ss.modmath.api;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "modmath.limits.body-bytes=256")
class ChunkedBodyLimitTest {
    @LocalServerPort int port;

    @Test
    void enforcesLimitForChunkedHttpRequests() throws Exception {
        String valid = "{\"op1\":1,\"op2\":2}";
        String boundary = valid + " ".repeat(256 - valid.length());
        try (var client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()) {
            assertEquals(200, send(client, boundary));
            assertEquals(413, send(client, boundary + " "));
            assertEquals(200, send(client, boundary, "/op;foo/gcd"));
            assertEquals(413, send(client, boundary + " ", "/op;foo/gcd"));
            assertEquals(200, send(client, boundary, "/op/%67cd"));
            assertEquals(413, send(client, boundary + " ", "/op/%67cd"));
        }
    }

    private int send(HttpClient client, String body) throws Exception {
        return send(client, body, "/op/gcd");
    }

    private int send(HttpClient client, String body, String path) throws Exception {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        // An unknown content length makes the HTTP/1.1 client use chunked transfer encoding.
        var publisher = HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(bytes));
        assertEquals(-1, publisher.contentLength());
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json").POST(publisher).build();
        return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
