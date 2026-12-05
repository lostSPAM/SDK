package com.lostspam.simple;

import java.util.Map;
import java.util.UUID;

public final class Example {
    private Example() {}

    public static void main(String[] args) throws Exception {
        // Replace both placeholders inside LostSpamSimple.java first.
        String result = LostSpamSimple.lostSpam(Map.of(
            "request_id", UUID.randomUUID().toString(),
            "domain", "example.com",
            "form_id", "contact",
            "fields", Map.of(
                "email", "john@example.com",
                "message", "Hello from the Java simple example."
            ),
            "sender_email", "john@example.com",
            "message", "Hello from the Java simple example.",
            "source", "java-simple-example"
        ));
        System.out.println(result);
    }
}
