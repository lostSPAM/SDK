package main

import (
    "encoding/json"
    "fmt"
    "log"
    "time"

    simple "github.com/lostspam/go-simple"
)

func main() {
    // Replace both placeholders inside ../lostspam.go first.
    result, err := simple.LostSpam(map[string]any{
        "request_id": fmt.Sprintf("go-simple-%d", time.Now().UnixNano()),
        "domain": "example.com",
        "form_id": "contact",
        "fields": map[string]any{
            "email": "john@example.com",
            "message": "Hello from the Go simple example.",
        },
        "sender_email": "john@example.com",
        "message": "Hello from the Go simple example.",
        "source": "go-simple-example",
    })
    if err != nil { log.Fatal(err) }
    output, err := json.MarshalIndent(result, "", "  ")
    if err != nil { log.Fatal(err) }
    fmt.Println(string(output))
}
