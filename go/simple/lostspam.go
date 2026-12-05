package simple

import (
    "bytes"
    "encoding/json"
    "fmt"
    "io"
    "net/http"
    "time"
)

// LostSpam performs one form check. Replace both placeholders before use.
func LostSpam(payload map[string]any) (map[string]any, error) {
    const apiURL = "https://lostspam.com/api/v1"
    const apiKey = "YOUR_ACTIVATION_KEY"
    const deviceID = "YOUR_STABLE_INSTALLATION_ID"
    client := &http.Client{Timeout: 15 * time.Second}
    send := func(path string, body any, token string) (map[string]any, error) {
        encoded, err := json.Marshal(body)
        if err != nil { return nil, err }
        request, err := http.NewRequest(http.MethodPost, apiURL+path, bytes.NewReader(encoded))
        if err != nil { return nil, err }
        request.Header.Set("Content-Type", "application/json")
        if token != "" { request.Header.Set("Authorization", "Bearer "+token) }
        response, err := client.Do(request)
        if err != nil { return nil, err }
        defer response.Body.Close()
        raw, err := io.ReadAll(response.Body)
        if err != nil { return nil, err }
        var result map[string]any
        if err := json.Unmarshal(raw, &result); err != nil { return nil, err }
        if response.StatusCode < 200 || response.StatusCode >= 300 { return nil, fmt.Errorf("lostspam HTTP %d: %s", response.StatusCode, string(raw)) }
        return result, nil
    }
    domain, _ := payload["domain"].(string)
    activation, err := send("/auth/activate", map[string]any{
        "activation_key": apiKey, "client_type": "custom", "client_name": "Go simple integration",
        "device_id": deviceID, "domain": domain,
    }, "")
    if err != nil { return nil, err }
    tokens, ok := activation["tokens"].(map[string]any)
    if !ok { return nil, fmt.Errorf("lostspam activation did not return tokens") }
    token, _ := tokens["accessToken"].(string)
    if token == "" { return nil, fmt.Errorf("lostspam activation did not return an access token") }
    return send("/form/check", payload, token)
}
