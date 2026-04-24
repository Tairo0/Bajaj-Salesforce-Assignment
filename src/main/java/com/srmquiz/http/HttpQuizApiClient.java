package com.srmquiz.http;

import com.srmquiz.domain.LeaderboardEntry;
import com.srmquiz.domain.PollResponse;
import com.srmquiz.domain.QuizEvent;
import com.srmquiz.domain.SubmitResponse;
import com.srmquiz.service.QuizApiClient;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class HttpQuizApiClient implements QuizApiClient {
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);

    private final URI baseUrl;
    private final HttpClient httpClient;

    public HttpQuizApiClient(URI baseUrl) {
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build();
    }

    @Override
    public PollResponse fetchMessages(String regNo, int pollIndex) throws IOException, InterruptedException {
        URI uri = URI.create(baseUrl + "/quiz/messages?regNo=" + encode(regNo) + "&poll=" + pollIndex);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        ensureSuccess("GET /quiz/messages", response);
        return parsePollResponse(response.body());
    }

    @Override
    public SubmitResponse submitLeaderboard(String regNo, List<LeaderboardEntry> leaderboard) throws IOException, InterruptedException {
        String body = buildSubmitPayload(regNo, leaderboard);
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/quiz/submit"))
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        ensureSuccess("POST /quiz/submit", response);
        return parseSubmitResponse(response.body());
    }

    public static String buildSubmitPayload(String regNo, List<LeaderboardEntry> leaderboard) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("regNo", regNo);

        List<Object> rows = new ArrayList<>();
        for (LeaderboardEntry entry : leaderboard) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("participant", entry.participant());
            row.put("totalScore", entry.totalScore());
            rows.add(row);
        }

        root.put("leaderboard", rows);
        return Json.stringify(root);
    }

    private PollResponse parsePollResponse(String body) {
        Map<String, Object> root = Json.parseObject(body);
        String regNo = requiredString(root, "regNo");
        String setId = optionalString(root, "setId");
        int pollIndex = requiredInt(root, "pollIndex");

        List<Object> rawEvents = requiredList(root, "events");
        List<QuizEvent> events = new ArrayList<>();
        for (Object rawEvent : rawEvents) {
            Map<String, Object> event = asObject(rawEvent, "events[]");
            events.add(new QuizEvent(
                    requiredString(event, "roundId"),
                    requiredString(event, "participant"),
                    requiredInt(event, "score")
            ));
        }

        return new PollResponse(regNo, setId, pollIndex, events);
    }

    private SubmitResponse parseSubmitResponse(String body) {
        Map<String, Object> root = Json.parseObject(body);
        return new SubmitResponse(
                optionalBoolean(root, "isCorrect"),
                optionalBoolean(root, "isIdempotent"),
                optionalInt(root, "submittedTotal"),
                optionalInt(root, "expectedTotal"),
                optionalString(root, "message")
        );
    }

    private static void ensureSuccess(String operation, HttpResponse<String> response) throws IOException {
        int status = response.statusCode();
        if (status < 200 || status >= 300) {
            throw new IOException(operation + " failed with HTTP " + status + ": " + response.body());
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asObject(Object value, String fieldName) {
        if (value instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        throw new IllegalArgumentException("Expected object for field: " + fieldName);
    }

    @SuppressWarnings("unchecked")
    private static List<Object> requiredList(Map<String, Object> root, String fieldName) {
        Object value = root.get(fieldName);
        if (value instanceof List<?> list) {
            return (List<Object>) list;
        }
        throw new IllegalArgumentException("Expected array for field: " + fieldName);
    }

    private static String requiredString(Map<String, Object> root, String fieldName) {
        Object value = root.get(fieldName);
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        throw new IllegalArgumentException("Expected string for field: " + fieldName);
    }

    private static String optionalString(Map<String, Object> root, String fieldName) {
        Object value = root.get(fieldName);
        return value == null ? "" : String.valueOf(value);
    }

    private static int requiredInt(Map<String, Object> root, String fieldName) {
        Object value = root.get(fieldName);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            return Integer.parseInt(text);
        }
        throw new IllegalArgumentException("Expected integer for field: " + fieldName);
    }

    private static int optionalInt(Map<String, Object> root, String fieldName) {
        Object value = root.get(fieldName);
        if (value == null) {
            return 0;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            return Integer.parseInt(text);
        }
        return 0;
    }

    private static boolean optionalBoolean(Map<String, Object> root, String fieldName) {
        Object value = root.get(fieldName);
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String text) {
            return Boolean.parseBoolean(text);
        }
        return false;
    }
}

