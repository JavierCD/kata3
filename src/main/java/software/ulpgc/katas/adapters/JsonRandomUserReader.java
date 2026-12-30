package software.ulpgc.katas.adapters;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import software.ulpgc.katas.domain.model.Gender;
import software.ulpgc.katas.domain.model.User;
import software.ulpgc.katas.ports.UserReader;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class JsonRandomUserReader implements UserReader {
    private final URI uri;
    private final Duration timeout;
    private final Gson gson = new Gson();

    public JsonRandomUserReader(String url) {
        this(URI.create(url), Duration.ofSeconds(5));
    }

    public JsonRandomUserReader(URI uri, Duration timeout) {
        this.uri = uri;
        this.timeout = timeout;
    }

    @Override
    public List<User> read() {
        try {
            return readFrom(uri);
        } catch (HttpTimeoutException e) {
            throw new IllegalStateException("Timeout error: no response after " + timeout.toMillis() + " ms", e);
        } catch (IOException e) {
            throw new IllegalStateException("Connection error: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Request interrupted", e);
        }
    }

    private List<User> readFrom(URI uri) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(timeout)
                .GET()
                .build();
        return readFrom(request);
    }

    private List<User> readFrom(HttpRequest request) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(timeout).build()) {
            return readFrom(client.send(request, HttpResponse.BodyHandlers.ofString()));
        }
    }

    private List<User> readFrom(HttpResponse<String> response) {
        if (response.statusCode() != 200) {
            throw new IllegalStateException("HTTP error: unexpected status code " + response.statusCode());
        }
        return readFrom(response.body());
    }

    private List<User> readFrom(String json) {
        try {
            JsonObject root = gson.fromJson(json, JsonObject.class);
            if (root == null || !root.has("results") || !root.get("results").isJsonArray()) {
                throw new IllegalArgumentException("Missing 'results' array in JSON");
            }
            return readFrom(root.getAsJsonArray("results"));
        } catch (JsonParseException | IllegalArgumentException e) {
            throw new IllegalStateException("Invalid JSON error: " + e.getMessage(), e);
        }
    }

    private List<User> readFrom(JsonArray items) {
        List<User> list = new ArrayList<>();
        for (JsonElement item : items) {
            list.add(readFrom(item));
        }
        return list;
    }

    private User readFrom(JsonElement item) {
        return readFrom(gson.fromJson(item, UserDto.class));
    }

    private User readFrom(UserDto dto) {
        if (dto == null || dto.name == null || dto.location == null || dto.dob == null || dto.gender == null) {
            throw new IllegalArgumentException("Incomplete user object in JSON");
        }
        return new User(
                dto.name.first + " " + dto.name.last,
                Gender.valueOf(dto.gender),
                dto.location.country,
                dto.dob.age
        );
    }
}