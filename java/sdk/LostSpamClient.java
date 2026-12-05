package com.lostspam;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Java 17+ client for every operation declared in api/openapi.json. */
public final class LostSpamClient {
    private static final Pattern ACCESS_TOKEN = Pattern.compile("\\\"accessToken\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private static final Pattern REFRESH_TOKEN = Pattern.compile("\\\"refreshToken\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private final HttpClient http;
    private final String apiUrl;
    private String accessToken = "";
    private String refreshToken = "";
    private String sessionCookie = "";
    private String csrfToken = "";

    public LostSpamClient() { this("https://lostspam.com/api/v1"); }

    public LostSpamClient(String apiUrl) {
        this.apiUrl = apiUrl.replaceAll("/+$", "");
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    public LostSpamClient setTokens(String access, String refresh) { accessToken = access; if (refresh != null && !refresh.isEmpty()) refreshToken = refresh; return this; }
    public LostSpamClient setSession(String cookie, String csrf) { sessionCookie = cookie == null ? "" : cookie; csrfToken = csrf == null ? "" : csrf; return this; }
    public String getHealth() throws Exception { return request("GET", "/health", null, null, null, "none"); }

    public String activateClient(Map<String, ?> payload) throws Exception {
        String result = request("POST", "/auth/activate", payload, null, null, "none");
        storeTokens(result);
        return result;
    }

    public String refreshToken(String refresh) throws Exception {
        String selected = refresh == null || refresh.isEmpty() ? refreshToken : refresh;
        String result = request("POST", "/auth/refresh", Map.of("refresh_token", selected), null, null, "none");
        storeTokens(result);
        return result;
    }

    public String revokeCurrentClient() throws Exception {
        String result = request("POST", "/auth/revoke", Collections.emptyMap(), null, null, "access");
        accessToken = ""; refreshToken = "";
        return result;
    }

    public String getLicenseStatus() throws Exception { return request("GET", "/license/status", null, null, null, "access"); }
    public String checkForm(Map<String, ?> payload) throws Exception { return request("POST", "/form/check", payload, null, null, "access"); }
    public String checkEmail(Map<String, ?> payload) throws Exception { return request("POST", "/email/check", payload, null, null, "access"); }
    public String checkAutoScope(Map<String, ?> payload) throws Exception { return request("POST", "/check", payload, null, null, "access"); }
    public String getCacheStats() throws Exception { return request("GET", "/cache/stats", null, null, null, "access"); }
    public String getSocialSettings() throws Exception { return request("GET", "/social/settings", null, null, null, "access"); }
    public String updateSocialSettings(Map<String, ?> payload) throws Exception { return request("PUT", "/social/settings", payload, null, null, "access"); }
    public String listSocialRules() throws Exception { return request("GET", "/rules", null, null, null, "access"); }
    public String createSocialRule(Map<String, ?> payload) throws Exception { return request("POST", "/rules", payload, null, null, "access"); }
    public String deleteSocialRule(String ruleId) throws Exception { return request("DELETE", "/rules", null, Map.of("rule_id", ruleId), null, "access"); }
    public String createFeedback(Map<String, ?> payload) throws Exception { return request("POST", "/report", payload, null, null, "access"); }
    public String stripeWebhook(String rawPayload, String signature) throws Exception { return send("POST", "/billing/stripe-webhook", rawPayload, null, Map.of("Stripe-Signature", signature), "none"); }
    public String getBrowserSession() throws Exception { return request("GET", "/auth/session", null, null, null, "session"); }
    public String getAccount() throws Exception { return request("GET", "/account", null, null, null, "session"); }
    public String updateAccount(Map<String, ?> payload) throws Exception { return request("PUT", "/account", payload, null, null, "session-csrf"); }
    public String revokeAccountClient(String activationId) throws Exception { return request("POST", "/account/activations/revoke", Map.of("activation_id", activationId), null, null, "session-csrf"); }
    public String listPlugins() throws Exception { return request("GET", "/plugins", null, null, null, "none"); }
    public String seedDemo() throws Exception { return request("POST", "/demo/seed", Collections.emptyMap(), null, null, "none"); }

    /** Forward-compatible low-level JSON request. */
    public String request(String method, String path, Object payload, Map<String, String> query, Map<String, String> headers, String auth) throws Exception {
        return send(method, path, payload == null ? null : json(payload), query, headers, auth);
    }

    private String send(String method, String path, String rawBody, Map<String, String> query, Map<String, String> headers, String auth) throws Exception {
        StringBuilder endpoint = new StringBuilder(apiUrl).append('/').append(path.replaceFirst("^/+", ""));
        if (query != null && !query.isEmpty()) {
            endpoint.append('?').append(query.entrySet().stream()
                .map(item -> encode(item.getKey()) + "=" + encode(item.getValue()))
                .collect(Collectors.joining("&")));
        }
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(endpoint.toString())).timeout(Duration.ofSeconds(15)).header("Accept", "application/json");
        if (rawBody != null) builder.header("Content-Type", "application/json");
        if ("access".equals(auth)) {
            if (accessToken.isEmpty()) throw new IllegalStateException("LostSpam access token is not set.");
            builder.header("Authorization", "Bearer " + accessToken);
        }
        if (("session".equals(auth) || "session-csrf".equals(auth)) && !sessionCookie.isEmpty()) builder.header("Cookie", "lostspam_session=" + sessionCookie);
        if ("session-csrf".equals(auth)) {
            if (csrfToken.isEmpty()) throw new IllegalStateException("LostSpam CSRF token is not set.");
            builder.header("X-CSRF-Token", csrfToken);
        }
        if (headers != null) headers.forEach(builder::header);
        builder.method(method.toUpperCase(), rawBody == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(rawBody));
        HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) throw new IllegalStateException(response.body().isEmpty() ? "LostSpam HTTP " + response.statusCode() : response.body());
        String body = response.body().isEmpty() ? "{}" : response.body();
        if (!(body.startsWith("{") || body.startsWith("["))) throw new IllegalStateException("LostSpam returned invalid JSON.");
        return body;
    }

    private void storeTokens(String body) {
        Matcher access = ACCESS_TOKEN.matcher(body);
        Matcher refresh = REFRESH_TOKEN.matcher(body);
        if (access.find()) accessToken = access.group(1);
        if (refresh.find()) refreshToken = refresh.group(1);
    }

    private static String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }

    public static String json(Object value) {
        if (value == null) return "null";
        if (value instanceof String) return "\"" + escape((String) value) + "\"";
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        if (value instanceof Map<?, ?>) return ((Map<?, ?>) value).entrySet().stream()
            .map(entry -> json(String.valueOf(entry.getKey())) + ":" + json(entry.getValue()))
            .collect(Collectors.joining(",", "{", "}"));
        if (value instanceof Iterable<?>) {
            StringBuilder output = new StringBuilder("[");
            for (Object item : (Iterable<?>) value) { if (output.length() > 1) output.append(','); output.append(json(item)); }
            return output.append(']').toString();
        }
        if (value.getClass().isArray()) {
            StringBuilder output = new StringBuilder("[");
            int length = java.lang.reflect.Array.getLength(value);
            for (int i = 0; i < length; i++) { if (i > 0) output.append(','); output.append(json(java.lang.reflect.Array.get(value, i))); }
            return output.append(']').toString();
        }
        return json(value.toString());
    }

    private static String escape(String value) {
        StringBuilder output = new StringBuilder();
        for (char character : value.toCharArray()) {
            switch (character) {
                case '\\': output.append("\\\\"); break;
                case '"': output.append("\\\""); break;
                case '\n': output.append("\\n"); break;
                case '\r': output.append("\\r"); break;
                case '\t': output.append("\\t"); break;
                default:
                    if (character < 0x20) output.append(String.format("\\u%04x", (int) character));
                    else output.append(character);
            }
        }
        return output.toString();
    }
}
