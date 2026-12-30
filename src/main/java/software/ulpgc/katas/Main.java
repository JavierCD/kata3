package software.ulpgc.katas;

import com.sun.net.httpserver.HttpServer;
import software.ulpgc.katas.adapters.JsonFileSummaryWriter;
import software.ulpgc.katas.adapters.JsonRandomUserReader;
import software.ulpgc.katas.domain.model.User;
import software.ulpgc.katas.domain.model.UserSummary;
import software.ulpgc.katas.ports.SummaryWriter;
import software.ulpgc.katas.ports.UserReader;
import software.ulpgc.katas.service.UserSummaryTransformer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

public class Main {
    private static final String API_URL = "https://randomuser.me/api/?results=5&nat=us,gb";

    public static void main(String[] args) throws IOException {
        UserSummaryTransformer transformer = new UserSummaryTransformer();

        // 1) Consulta real a randomuser.me -> transformación -> fichero JSON UTF-8
        System.out.println("=== 1. Live API Request ===");
        Path liveOutput = Path.of("output/users-summary.json");
        UserReader liveReader = new JsonRandomUserReader(API_URL);
        List<User> users = liveReader.read();
        UserSummary summary = transformer.summarize(users);
        SummaryWriter writer = new JsonFileSummaryWriter(liveOutput);
        writer.write(summary);
        System.out.println("Saved to " + liveOutput + ":\n" + Files.readString(liveOutput, StandardCharsets.UTF_8));

        // 2) Verificación controlada con servidor HTTP local (respuesta conocida + 3 errores diferenciados)
        runControlledVerification(transformer);
    }

    private static void runControlledVerification(UserSummaryTransformer transformer) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        String baseUrl = "http://localhost:" + server.getAddress().getPort();

        String sampleJson = """
                {
                  "results": [
                    {"gender": "female", "name": {"first": "Ana", "last": "Hill"}, "location": {"country": "United States"}, "dob": {"age": 29}},
                    {"gender": "male", "name": {"first": "John", "last": "Doe"}, "location": {"country": "United Kingdom"}, "dob": {"age": 34}}
                  ]
                }
                """;

        server.createContext("/ok", ex -> send(ex, 200, sampleJson));
        server.createContext("/error", ex -> send(ex, 500, "{\"error\":\"server failure\"}"));
        server.createContext("/invalid", ex -> send(ex, 200, "{not-valid-json"));
        server.createContext("/slow", ex -> {
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            send(ex, 200, sampleJson);
        });
        server.start();

        try {
            System.out.println("=== 2. Controlled Verification (Known JSON) ===");
            Path localOutput = Path.of("output/local-summary.json");
            UserSummary localSummary = transformer.summarize(new JsonRandomUserReader(baseUrl + "/ok").read());
            new JsonFileSummaryWriter(localOutput).write(localSummary);
            System.out.println(Files.readString(localOutput, StandardCharsets.UTF_8));

            System.out.println("=== 3. Differentiated Error Handling ===");
            runExpectingError("HTTP 500", new JsonRandomUserReader(baseUrl + "/error"));
            runExpectingError("Invalid JSON", new JsonRandomUserReader(baseUrl + "/invalid"));
            runExpectingError("Timeout", new JsonRandomUserReader(URI.create(baseUrl + "/slow"), Duration.ofMillis(100)));
        } finally {
            server.stop(0);
        }
    }

    private static void send(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static void runExpectingError(String label, UserReader reader) {
        try {
            reader.read();
        } catch (RuntimeException e) {
            System.out.println(label + " -> " + e.getMessage());
        }
    }
}