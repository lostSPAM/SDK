package com.lostspam.simple;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

public final class LostSpamSimple {
    private LostSpamSimple() {}

    public static String lostSpam(Map<String, ?> payload) throws Exception {
        final String apiUrl = "https://lostspam.com/api/v1";
        final String apiKey = "YOUR_ACTIVATION_KEY";
        final String deviceId = "YOUR_STABLE_INSTALLATION_ID";
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        String activationJson = json(Map.of(
            "activation_key", apiKey,
            "client_type", "custom",
            "client_name", "Java simple integration",
            "device_id", deviceId,
            "domain", String.valueOf(payload.containsKey("domain") ? payload.get("domain") : "")
        ));
        HttpResponse<String> activation = http.send(HttpRequest.newBuilder(URI.create(apiUrl + "/auth/activate"))
            .timeout(Duration.ofSeconds(15)).header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(activationJson)).build(), HttpResponse.BodyHandlers.ofString());
        if (activation.statusCode() < 200 || activation.statusCode() >= 300) throw new IllegalStateException(activation.body());
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\\"accessToken\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(activation.body());
        if (!matcher.find()) throw new IllegalStateException("LostSpam activation did not return an access token.");
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(apiUrl + "/form/check"))
            .timeout(Duration.ofSeconds(15)).header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + matcher.group(1))
            .POST(HttpRequest.BodyPublishers.ofString(json(payload))).build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) throw new IllegalStateException(response.body());
        return response.body();
    }

    private static String json(Object value) {
        if (value == null) return "null";
        if (value instanceof String) return "\"" + ((String) value).replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\"";
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        if (value instanceof Map<?, ?>) return ((Map<?, ?>) value).entrySet().stream()
            .map(entry -> json(String.valueOf(entry.getKey())) + ":" + json(entry.getValue()))
            .collect(Collectors.joining(",", "{", "}"));
        if (value instanceof Iterable<?>) {
            StringBuilder result = new StringBuilder("[");
            for (Object item : (Iterable<?>) value) { if (result.length() > 1) result.append(','); result.append(json(item)); }
            return result.append(']').toString();
        }
        return json(value.toString());
    }
}
