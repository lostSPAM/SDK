package lostspam

import (
    "bytes"
    "context"
    "encoding/json"
    "fmt"
    "io"
    "net/http"
    "net/url"
    "strings"
    "time"
)

// Client implements every operation declared in api/openapi.json.
type Client struct {
    APIURL       string
    AccessToken string
    RefreshToken string
    SessionCookie string
    CSRFToken string
    HTTP *http.Client
}

func New(apiURL string) *Client {
    if apiURL == "" { apiURL = "https://lostspam.com/api/v1" }
    return &Client{APIURL: strings.TrimRight(apiURL, "/"), HTTP: &http.Client{Timeout: 15 * time.Second}}
}

func (c *Client) SetTokens(access, refresh string) *Client { c.AccessToken = access; if refresh != "" { c.RefreshToken = refresh }; return c }
func (c *Client) SetSession(cookie, csrf string) *Client { c.SessionCookie = cookie; c.CSRFToken = csrf; return c }
func (c *Client) GetHealth(ctx context.Context) (map[string]any, error) { return c.Request(ctx, http.MethodGet, "/health", nil, nil, nil, "none") }

func (c *Client) ActivateClient(ctx context.Context, payload any) (map[string]any, error) {
    result, err := c.Request(ctx, http.MethodPost, "/auth/activate", payload, nil, nil, "none")
    if err == nil { c.storeTokens(result) }
    return result, err
}

func (c *Client) RefreshToken(ctx context.Context, refresh string) (map[string]any, error) {
    if refresh == "" { refresh = c.RefreshToken }
    result, err := c.Request(ctx, http.MethodPost, "/auth/refresh", map[string]any{"refresh_token": refresh}, nil, nil, "none")
    if err == nil { c.storeTokens(result) }
    return result, err
}

func (c *Client) RevokeCurrentClient(ctx context.Context) (map[string]any, error) {
    result, err := c.Request(ctx, http.MethodPost, "/auth/revoke", map[string]any{}, nil, nil, "access")
    if err == nil { c.AccessToken = ""; c.RefreshToken = "" }
    return result, err
}

func (c *Client) GetLicenseStatus(ctx context.Context) (map[string]any, error) { return c.Request(ctx, http.MethodGet, "/license/status", nil, nil, nil, "access") }
func (c *Client) CheckForm(ctx context.Context, payload any) (map[string]any, error) { return c.Request(ctx, http.MethodPost, "/form/check", payload, nil, nil, "access") }
func (c *Client) CheckEmail(ctx context.Context, payload any) (map[string]any, error) { return c.Request(ctx, http.MethodPost, "/email/check", payload, nil, nil, "access") }
func (c *Client) CheckAutoScope(ctx context.Context, payload any) (map[string]any, error) { return c.Request(ctx, http.MethodPost, "/check", payload, nil, nil, "access") }
func (c *Client) GetCacheStats(ctx context.Context) (map[string]any, error) { return c.Request(ctx, http.MethodGet, "/cache/stats", nil, nil, nil, "access") }
func (c *Client) GetSocialSettings(ctx context.Context) (map[string]any, error) { return c.Request(ctx, http.MethodGet, "/social/settings", nil, nil, nil, "access") }
func (c *Client) UpdateSocialSettings(ctx context.Context, payload any) (map[string]any, error) { return c.Request(ctx, http.MethodPut, "/social/settings", payload, nil, nil, "access") }
func (c *Client) ListSocialRules(ctx context.Context) (map[string]any, error) { return c.Request(ctx, http.MethodGet, "/rules", nil, nil, nil, "access") }
func (c *Client) CreateSocialRule(ctx context.Context, payload any) (map[string]any, error) { return c.Request(ctx, http.MethodPost, "/rules", payload, nil, nil, "access") }
func (c *Client) DeleteSocialRule(ctx context.Context, ruleID string) (map[string]any, error) { return c.Request(ctx, http.MethodDelete, "/rules", nil, url.Values{"rule_id": {ruleID}}, nil, "access") }
func (c *Client) CreateFeedback(ctx context.Context, payload any) (map[string]any, error) { return c.Request(ctx, http.MethodPost, "/report", payload, nil, nil, "access") }
func (c *Client) StripeWebhook(ctx context.Context, rawPayload []byte, signature string) (map[string]any, error) { return c.Request(ctx, http.MethodPost, "/billing/stripe-webhook", json.RawMessage(rawPayload), nil, http.Header{"Stripe-Signature": {signature}}, "none") }
func (c *Client) GetBrowserSession(ctx context.Context) (map[string]any, error) { return c.Request(ctx, http.MethodGet, "/auth/session", nil, nil, nil, "session") }
func (c *Client) GetAccount(ctx context.Context) (map[string]any, error) { return c.Request(ctx, http.MethodGet, "/account", nil, nil, nil, "session") }
func (c *Client) UpdateAccount(ctx context.Context, payload any) (map[string]any, error) { return c.Request(ctx, http.MethodPut, "/account", payload, nil, nil, "session-csrf") }
func (c *Client) RevokeAccountClient(ctx context.Context, activationID string) (map[string]any, error) { return c.Request(ctx, http.MethodPost, "/account/activations/revoke", map[string]any{"activation_id": activationID}, nil, nil, "session-csrf") }
func (c *Client) ListPlugins(ctx context.Context) (map[string]any, error) { return c.Request(ctx, http.MethodGet, "/plugins", nil, nil, nil, "none") }
func (c *Client) SeedDemo(ctx context.Context) (map[string]any, error) { return c.Request(ctx, http.MethodPost, "/demo/seed", map[string]any{}, nil, nil, "none") }

// Request is the forward-compatible low-level JSON request method.
func (c *Client) Request(ctx context.Context, method, path string, payload any, query url.Values, headers http.Header, auth string) (map[string]any, error) {
    var body io.Reader
    if payload != nil {
        encoded, err := json.Marshal(payload)
        if err != nil { return nil, err }
        body = bytes.NewReader(encoded)
    }
    endpoint := c.APIURL + "/" + strings.TrimLeft(path, "/")
    if len(query) > 0 { endpoint += "?" + query.Encode() }
    request, err := http.NewRequestWithContext(ctx, method, endpoint, body)
    if err != nil { return nil, err }
    request.Header.Set("Accept", "application/json")
    if payload != nil { request.Header.Set("Content-Type", "application/json") }
    for key, values := range headers { for _, value := range values { request.Header.Add(key, value) } }
    if auth == "access" {
        if c.AccessToken == "" { return nil, fmt.Errorf("lostspam access token is not set") }
        request.Header.Set("Authorization", "Bearer "+c.AccessToken)
    }
    if (auth == "session" || auth == "session-csrf") && c.SessionCookie != "" { request.Header.Set("Cookie", "lostspam_session="+c.SessionCookie) }
    if auth == "session-csrf" {
        if c.CSRFToken == "" { return nil, fmt.Errorf("lostspam CSRF token is not set") }
        request.Header.Set("X-CSRF-Token", c.CSRFToken)
    }
    httpClient := c.HTTP
    if httpClient == nil { httpClient = &http.Client{Timeout: 15 * time.Second} }
    response, err := httpClient.Do(request)
    if err != nil { return nil, err }
    defer response.Body.Close()
    raw, err := io.ReadAll(response.Body)
    if err != nil { return nil, err }
    var result map[string]any
    if len(raw) == 0 { result = map[string]any{} } else if err := json.Unmarshal(raw, &result); err != nil { return nil, fmt.Errorf("lostspam returned invalid JSON: %w", err) }
    if response.StatusCode < 200 || response.StatusCode >= 300 { return result, fmt.Errorf("lostspam HTTP %d: %s", response.StatusCode, string(raw)) }
    return result, nil
}

func (c *Client) storeTokens(result map[string]any) {
    tokenSource := result
    if nested, ok := result["tokens"].(map[string]any); ok { tokenSource = nested }
    if token, ok := tokenSource["accessToken"].(string); ok && token != "" { c.AccessToken = token }
    if token, ok := tokenSource["refreshToken"].(string); ok && token != "" { c.RefreshToken = token }
}
