using System;
using System.Collections.Generic;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text;
using System.Text.Json;
using System.Threading;
using System.Threading.Tasks;

namespace LostSpam;

/// <summary>Client for every operation declared in api/openapi.json.</summary>
public sealed class LostSpamClient
{
    private readonly HttpClient http;
    private readonly string apiUrl;
    private string accessToken = "";
    private string refreshToken = "";
    private string sessionCookie = "";
    private string csrfToken = "";

    public LostSpamClient(HttpClient http, string apiUrl = "https://lostspam.com/api/v1")
    {
        this.http = http ?? throw new ArgumentNullException(nameof(http));
        this.apiUrl = apiUrl.TrimEnd('/');
    }

    public LostSpamClient SetTokens(string access, string refresh = "") { accessToken = access; if (!string.IsNullOrEmpty(refresh)) refreshToken = refresh; return this; }
    public LostSpamClient SetSession(string cookie, string csrf = "") { sessionCookie = cookie; csrfToken = csrf; return this; }
    public Task<JsonDocument> GetHealthAsync(CancellationToken token = default) => RequestAsync(HttpMethod.Get, "/health", token: token);

    public async Task<JsonDocument> ActivateClientAsync(object payload, CancellationToken token = default)
    {
        var result = await RequestAsync(HttpMethod.Post, "/auth/activate", payload, token: token);
        StoreTokens(result);
        return result;
    }

    public async Task<JsonDocument> RefreshTokenAsync(string refresh = "", CancellationToken token = default)
    {
        var result = await RequestAsync(HttpMethod.Post, "/auth/refresh", new { refresh_token = string.IsNullOrEmpty(refresh) ? refreshToken : refresh }, token: token);
        StoreTokens(result);
        return result;
    }

    public async Task<JsonDocument> RevokeCurrentClientAsync(CancellationToken token = default)
    {
        var result = await RequestAsync(HttpMethod.Post, "/auth/revoke", new { }, auth: "access", token: token);
        accessToken = ""; refreshToken = "";
        return result;
    }

    public Task<JsonDocument> GetLicenseStatusAsync(CancellationToken token = default) => RequestAsync(HttpMethod.Get, "/license/status", auth: "access", token: token);
    public Task<JsonDocument> CheckFormAsync(object payload, CancellationToken token = default) => RequestAsync(HttpMethod.Post, "/form/check", payload, auth: "access", token: token);
    public Task<JsonDocument> CheckEmailAsync(object payload, CancellationToken token = default) => RequestAsync(HttpMethod.Post, "/email/check", payload, auth: "access", token: token);
    public Task<JsonDocument> CheckAutoScopeAsync(object payload, CancellationToken token = default) => RequestAsync(HttpMethod.Post, "/check", payload, auth: "access", token: token);
    public Task<JsonDocument> GetCacheStatsAsync(CancellationToken token = default) => RequestAsync(HttpMethod.Get, "/cache/stats", auth: "access", token: token);
    public Task<JsonDocument> GetSocialSettingsAsync(CancellationToken token = default) => RequestAsync(HttpMethod.Get, "/social/settings", auth: "access", token: token);
    public Task<JsonDocument> UpdateSocialSettingsAsync(object payload, CancellationToken token = default) => RequestAsync(HttpMethod.Put, "/social/settings", payload, auth: "access", token: token);
    public Task<JsonDocument> ListSocialRulesAsync(CancellationToken token = default) => RequestAsync(HttpMethod.Get, "/rules", auth: "access", token: token);
    public Task<JsonDocument> CreateSocialRuleAsync(object payload, CancellationToken token = default) => RequestAsync(HttpMethod.Post, "/rules", payload, auth: "access", token: token);
    public Task<JsonDocument> DeleteSocialRuleAsync(string ruleId, CancellationToken token = default) => RequestAsync(HttpMethod.Delete, "/rules", query: new Dictionary<string, string> { ["rule_id"] = ruleId }, auth: "access", token: token);
    public Task<JsonDocument> CreateFeedbackAsync(object payload, CancellationToken token = default) => RequestAsync(HttpMethod.Post, "/report", payload, auth: "access", token: token);
    public Task<JsonDocument> StripeWebhookAsync(string rawPayload, string signature, CancellationToken token = default) => RequestAsync(HttpMethod.Post, "/billing/stripe-webhook", rawBody: rawPayload, headers: new Dictionary<string, string> { ["Stripe-Signature"] = signature }, token: token);
    public Task<JsonDocument> GetBrowserSessionAsync(CancellationToken token = default) => RequestAsync(HttpMethod.Get, "/auth/session", auth: "session", token: token);
    public Task<JsonDocument> GetAccountAsync(CancellationToken token = default) => RequestAsync(HttpMethod.Get, "/account", auth: "session", token: token);
    public Task<JsonDocument> UpdateAccountAsync(object payload, CancellationToken token = default) => RequestAsync(HttpMethod.Put, "/account", payload, auth: "session-csrf", token: token);
    public Task<JsonDocument> RevokeAccountClientAsync(string activationId, CancellationToken token = default) => RequestAsync(HttpMethod.Post, "/account/activations/revoke", new { activation_id = activationId }, auth: "session-csrf", token: token);
    public Task<JsonDocument> ListPluginsAsync(CancellationToken token = default) => RequestAsync(HttpMethod.Get, "/plugins", token: token);
    public Task<JsonDocument> SeedDemoAsync(CancellationToken token = default) => RequestAsync(HttpMethod.Post, "/demo/seed", new { }, token: token);

    public async Task<JsonDocument> RequestAsync(
        HttpMethod method,
        string path,
        object? payload = null,
        IReadOnlyDictionary<string, string>? query = null,
        IReadOnlyDictionary<string, string>? headers = null,
        string auth = "none",
        string? rawBody = null,
        CancellationToken token = default)
    {
        var url = new StringBuilder(apiUrl).Append('/').Append(path.TrimStart('/'));
        if (query is { Count: > 0 }) {
            var first = true;
            foreach (var item in query) {
                url.Append(first ? '?' : '&').Append(Uri.EscapeDataString(item.Key)).Append('=').Append(Uri.EscapeDataString(item.Value));
                first = false;
            }
        }
        using var request = new HttpRequestMessage(method, url.ToString());
        if (rawBody != null) request.Content = new StringContent(rawBody, Encoding.UTF8, "application/json");
        else if (payload != null) request.Content = JsonContent.Create(payload);
        request.Headers.Accept.Add(new MediaTypeWithQualityHeaderValue("application/json"));
        if (auth == "access") {
            if (string.IsNullOrEmpty(accessToken)) throw new InvalidOperationException("LostSpam access token is not set.");
            request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", accessToken);
        }
        if ((auth == "session" || auth == "session-csrf") && !string.IsNullOrEmpty(sessionCookie))
            request.Headers.TryAddWithoutValidation("Cookie", "lostspam_session=" + sessionCookie);
        if (auth == "session-csrf") {
            if (string.IsNullOrEmpty(csrfToken)) throw new InvalidOperationException("LostSpam CSRF token is not set.");
            request.Headers.TryAddWithoutValidation("X-CSRF-Token", csrfToken);
        }
        if (headers != null) foreach (var item in headers) request.Headers.TryAddWithoutValidation(item.Key, item.Value);
        using var response = await http.SendAsync(request, token);
        var raw = await response.Content.ReadAsStringAsync(token);
        if (!response.IsSuccessStatusCode) throw new InvalidOperationException(string.IsNullOrEmpty(raw) ? $"LostSpam HTTP {(int)response.StatusCode}" : raw);
        try { return JsonDocument.Parse(string.IsNullOrEmpty(raw) ? "{}" : raw); }
        catch (JsonException error) { throw new InvalidOperationException("LostSpam returned invalid JSON.", error); }
    }

    private void StoreTokens(JsonDocument result)
    {
        var root = result.RootElement;
        if (root.TryGetProperty("tokens", out var tokens)) root = tokens;
        if (root.TryGetProperty("accessToken", out var access)) accessToken = access.GetString() ?? accessToken;
        if (root.TryGetProperty("refreshToken", out var refresh)) refreshToken = refresh.GetString() ?? refreshToken;
    }
}
