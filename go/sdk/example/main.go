package main

import (
    "context"
    "encoding/json"
    "fmt"
    "log"
    "time"

    lostspam "github.com/lostspam/go-sdk"
)

func main() {
    ctx := context.Background()
    client := lostspam.New("https://lostspam.com/api/v1")
    _, err := client.ActivateClient(ctx, map[string]any{
        "activation_key": "YOUR_ACTIVATION_KEY",
        "client_type": "custom",
        "client_name": "Go SDK example",
        "device_id": "YOUR_STABLE_INSTALLATION_ID",
        "domain": "example.com",
    })
    if err != nil { log.Fatal(err) }
    result, err := client.CheckForm(ctx, map[string]any{
        "request_id": fmt.Sprintf("go-sdk-%d", time.Now().UnixNano()),
        "domain": "example.com",
        "form_id": "contact",
        "fields": map[string]any{
            "email": "john@example.com",
            "message": "Hello from the Go SDK example.",
        },
        "sender_email": "john@example.com",
        "message": "Hello from the Go SDK example.",
        "source": "go-sdk-example",
    })
    if err != nil { log.Fatal(err) }
    output, err := json.MarshalIndent(result, "", "  ")
    if err != nil { log.Fatal(err) }
    fmt.Println(string(output))
}
