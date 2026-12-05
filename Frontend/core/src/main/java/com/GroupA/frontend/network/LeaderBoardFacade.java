package com.GroupA.frontend.network;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net.HttpMethods;
import com.badlogic.gdx.Net.HttpRequest;
import com.badlogic.gdx.Net.HttpResponse;
import com.badlogic.gdx.Net.HttpResponseListener;
import com.badlogic.gdx.net.HttpRequestBuilder;
import com.badlogic.gdx.net.HttpStatus;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class LeaderBoardFacade {
    private static final String BASE_URL = "http://localhost:8080/api";
    private static final int TIMEOUT_MS = 3000;

    private final Json json;
    private final JsonReader jsonReader = new JsonReader();

    public LeaderBoardFacade() {
        json = new Json();
        json.setOutputType(JsonWriter.OutputType.json);
        json.setUsePrototypes(false);
        json.setIgnoreUnknownFields(true);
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
            .url(BASE_URL + path)
            .header("Content-Type", "application/json")
            .content(json.toJson(new AccountPayload(username)))
            .timeout(TIMEOUT_MS)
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
            .url(BASE_URL + "/scores")
            .header("Content-Type", "application/json")
            .content(json.toJson(new ScoreSubmission(playerName, point)))
            .timeout(TIMEOUT_MS)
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
            .url(BASE_URL + path)
            .timeout(TIMEOUT_MS)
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
