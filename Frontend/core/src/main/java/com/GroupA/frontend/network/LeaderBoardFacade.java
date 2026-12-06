package com.GroupA.frontend.network;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net.HttpMethods;
import com.badlogic.gdx.Net.HttpRequest;
import com.badlogic.gdx.Net.HttpResponse;
import com.badlogic.gdx.Net.HttpResponseListener;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.net.HttpRequestBuilder;
import com.badlogic.gdx.net.HttpStatus;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.Consumer;

public class LeaderBoardFacade {
    private static final String DEFAULT_BASE_URL = "http://localhost:8080/api";
    private static final int DEFAULT_TIMEOUT_MS = 45000;
    private static final String CONFIG_FILE = "config.properties";
    private static final String SYS_PROP_API_URL = "somahjong.api.url";
    private static final String ENV_API_URL = "SOMAHJONG_API_URL";

    private final String baseUrl;
    private final int timeoutMs;
    private final Json json;
    private final JsonReader jsonReader = new JsonReader();

    public LeaderBoardFacade() {
        this(resolveInitialConfig());
    }

    private LeaderBoardFacade(ResolvedConfig config) {
        this(config.baseUrl, config.timeoutMs);
    }

    public LeaderBoardFacade(String baseUrl, int timeoutMs) {
        this.baseUrl = normalizeBaseUrl(baseUrl);
        this.timeoutMs = (timeoutMs > 0) ? timeoutMs : DEFAULT_TIMEOUT_MS;
        this.json = new Json();
        this.json.setOutputType(JsonWriter.OutputType.json);
        this.json.setUsePrototypes(false);
        this.json.setIgnoreUnknownFields(true);
        System.out.println("[LeaderBoardFacade] Using backend: " + this.baseUrl + " (timeout=" + this.timeoutMs + "ms)");
    }

    private static final class ResolvedConfig {
        final String baseUrl;
        final int timeoutMs;

        ResolvedConfig(String baseUrl, int timeoutMs) {
            this.baseUrl = baseUrl;
            this.timeoutMs = timeoutMs;
        }
    }

    private static ResolvedConfig resolveInitialConfig() {
        Properties props = loadProperties();
        String url = firstNonBlank(
            System.getProperty(SYS_PROP_API_URL),
            System.getenv(ENV_API_URL),
            props.getProperty("api.baseUrl"),
            DEFAULT_BASE_URL
        );
        int timeout = parsePositiveInt(props.getProperty("api.timeoutMs"), DEFAULT_TIMEOUT_MS);
        return new ResolvedConfig(url, timeout);
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        if (Gdx.files == null) {
            return props;
        }
        FileHandle handle = Gdx.files.internal(CONFIG_FILE);
        if (handle != null && handle.exists()) {
            try (InputStream in = handle.read()) {
                props.load(in);
            } catch (IOException | RuntimeException e) {
                System.out.println("[LeaderBoardFacade] Could not read " + CONFIG_FILE + ": " + e.getMessage());
            }
        }
        return props;
    }

    private static String firstNonBlank(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.trim().isEmpty()) {
                return candidate.trim();
            }
        }
        return DEFAULT_BASE_URL;
    }

    private static String normalizeBaseUrl(String rawUrl) {
        String trimmed = (rawUrl != null) ? rawUrl.trim() : "";
        if (trimmed.isEmpty()) {
            return DEFAULT_BASE_URL;
        }
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed.isEmpty() ? DEFAULT_BASE_URL : trimmed;
    }

    private static int parsePositiveInt(String raw, int fallback) {
        if (raw == null || raw.trim().isEmpty()) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return parsed > 0 ? parsed : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static class ScoreSubmission {
        private String playerName;
        private int point;

        private ScoreSubmission() {}

        private ScoreSubmission(String playerName, int point) {
            this.playerName = playerName;
            this.point = point;
        }
    }

    private static class AccountPayload {
        private String username;

        private AccountPayload() {}

        private AccountPayload(String username) {
            this.username = username;
        }
    }

    public void checkHealth(Consumer<Boolean> onResult) {
        send(get("/health"),
            (status, body) -> onResult.accept(status == HttpStatus.SC_OK),
            err -> onResult.accept(false));
    }

    public void registerAccount(String username, Consumer<AccountInfo> onSuccess, Consumer<String> onError) {
        sendAccountRequest("/accounts/register", HttpStatus.SC_CREATED, username, onSuccess, onError);
    }

    public void loginAccount(String username, Consumer<AccountInfo> onSuccess, Consumer<String> onError) {
        sendAccountRequest("/accounts/login", HttpStatus.SC_OK, username, onSuccess, onError);
    }

    private void sendAccountRequest(
        String path,
        int expectedStatus,
        String username,
        Consumer<AccountInfo> onSuccess,
        Consumer<String> onError
    ) {
        HttpRequest request = new HttpRequestBuilder().newRequest()
            .method(HttpMethods.POST)
            .url(baseUrl + path)
            .header("Content-Type", "application/json")
            .content(json.toJson(new AccountPayload(username)))
            .timeout(timeoutMs)
            .build();

        send(request, (status, body) -> {
            if (status == expectedStatus) {
                onSuccess.accept(json.fromJson(AccountInfo.class, body));
            } else {
                onError.accept(extractErrorMessage(status, body, "Account request failed"));
            }
        }, onError);
    }

    public void submitScore(String playerName, long points, Consumer<LeaderBoardEntry> onSaved, Consumer<String> onError) {
        int point = (int) Math.max(0L, Math.min((long) Integer.MAX_VALUE, points));

        HttpRequest request = new HttpRequestBuilder().newRequest()
            .method(HttpMethods.POST)
            .url(baseUrl + "/scores")
            .header("Content-Type", "application/json")
            .content(json.toJson(new ScoreSubmission(playerName, point)))
            .timeout(timeoutMs)
            .build();

        send(request, (status, body) -> {
            if (status == HttpStatus.SC_CREATED || status == HttpStatus.SC_OK) {
                onSaved.accept(json.fromJson(LeaderBoardEntry.class, body));
            } else {
                onError.accept(extractErrorMessage(status, body, "Submit failed"));
            }
        }, onError);
    }

    @SuppressWarnings("unchecked")
    public void fetchLeaderboard(int limit, Consumer<List<LeaderBoardEntry>> onLoaded, Consumer<String> onError) {
        send(get("/scores/leaderboard?limit=" + limit), (status, body) -> {
            if (status == HttpStatus.SC_OK) {
                Array<LeaderBoardEntry> entries = json.fromJson(Array.class, LeaderBoardEntry.class, body);
                List<LeaderBoardEntry> result = new ArrayList<>();
                if (entries != null) {
                    for (LeaderBoardEntry entry : entries) {
                        result.add(entry);
                    }
                }
                onLoaded.accept(result);
            } else {
                onError.accept("Leaderboard failed (HTTP " + status + ")");
            }
        }, onError);
    }

    // ====================================================
    // Boilerplate HTTP & Thread Dispatch
    // ====================================================
    private interface ResponseHandler {
        void handle(int status, String body);
    }

    private HttpRequest get(String path) {
        return new HttpRequestBuilder().newRequest()
            .method(HttpMethods.GET)
            .url(baseUrl + path)
            .timeout(timeoutMs)
            .build();
    }

    private void send(HttpRequest request, ResponseHandler onResponse, Consumer<String> onError) {
        if (Gdx.net == null) {
            onError.accept("Scoreboard offline");
            return;
        }
        Gdx.net.sendHttpRequest(request, new HttpResponseListener() {
            @Override
            public void handleHttpResponse(HttpResponse response) {
                int status = response.getStatus().getStatusCode();
                String body = response.getResultAsString();
                onRenderThread(() -> {
                    try {
                        onResponse.handle(status, body);
                    } catch (RuntimeException e) {
                        onError.accept("Unreadable reply from backend");
                    }
                });
            }

            @Override
            public void failed(Throwable t) {
                System.out.println("[LeaderBoardFacade] Backend unreachable: " + t.getMessage());
                onRenderThread(() -> onError.accept("Leaderboard offline"));
            }

            @Override
            public void cancelled() {
                onRenderThread(() -> onError.accept("Request cancelled"));
            }
        });
    }

    private String extractErrorMessage(int status, String body, String fallback) {
        if (body != null && !body.trim().isEmpty()) {
            try {
                JsonValue parsed = jsonReader.parse(body);
                if (parsed != null && parsed.has("error")) {
                    String err = parsed.getString("error", "");
                    if (!err.trim().isEmpty()) {
                        return err.trim();
                    }
                }
            } catch (RuntimeException ignored) {
            }
        }
        return fallback + " (HTTP " + status + ")";
    }

    private void onRenderThread(Runnable task) {
        if (Gdx.app != null) {
            Gdx.app.postRunnable(task);
        } else {
            task.run();
        }
    }
}
