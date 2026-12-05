<?php

declare(strict_types=1);

require_once __DIR__ . '/lostspam.php';

// First replace YOUR_ACTIVATION_KEY and YOUR_STABLE_INSTALLATION_ID
// inside lostspam.php. Keep the key on the server.
$payload = [
    'request_id' => bin2hex(random_bytes(16)),
    'domain' => 'example.com',
    'form_id' => 'contact',
    'fields' => [
        'name' => 'John Example',
        'email' => 'john@example.com',
        'message' => 'Hello from the PHP simple example.',
    ],
    'sender_email' => 'john@example.com',
    'message' => 'Hello from the PHP simple example.',
    'source' => 'php-simple-example',
];

try {
    $result = lostspam($payload);
    echo json_encode($result, JSON_PRETTY_PRINT | JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES) . PHP_EOL;
} catch (Throwable $error) {
    fwrite(STDERR, 'LostSpam error: ' . $error->getMessage() . PHP_EOL);
    exit(1);
}
