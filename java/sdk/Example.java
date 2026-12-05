package com.lostspam;

import java.util.Map;
import java.util.UUID;

public final class Example {
    private Example() {}

    public static void main(String[] args) throws Exception {
        LostSpamClient client = new LostSpamClient();
        client.activateClient(Map.of(
            "activation_key", "YOUR_ACTIVATION_KEY",
            "client_type", "custom",
            "client_name", "Java SDK example",
            "device_id", "YOUR_STABLE_INSTALLATION_ID",
            "domain", "example.com"
        ));
        String result = client.checkForm(Map.of(
            "request_id", UUID.randomUUID().toString(),
            "domain", "example.com",
            "form_id", "contact",
            "fields", Map.of(
                "email", "john@example.com",
                "message", "Hello from the Java SDK example."
            ),
            "sender_email", "john@example.com",
            "message", "Hello from the Java SDK example.",
            "source", "java-sdk-example"
        ));
        System.out.println(result);
    }
}
