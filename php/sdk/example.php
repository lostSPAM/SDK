<?php

declare(strict_types=1);

require_once __DIR__ . '/LostSpamClient.php';

$client = new LostSpamClient('https://lostspam.com/api/v1');

try {
    // activateClient() stores returned access and refresh JWE tokens in memory.
    $client->activateClient([
        'activation_key' => 'YOUR_ACTIVATION_KEY',
        'client_type' => 'custom',
        'client_name' => 'PHP SDK example',
        'device_id' => 'YOUR_STABLE_INSTALLATION_ID',
        'domain' => 'example.com',
    ]);

    $result = $client->checkForm([
        'request_id' => bin2hex(random_bytes(16)),
        'domain' => 'example.com',
        'form_id' => 'contact',
        'fields' => [
            'name' => 'John Example',
            'email' => 'john@example.com',
            'message' => 'Hello from the PHP SDK example.',
        ],
        'sender_email' => 'john@example.com',
        'message' => 'Hello from the PHP SDK example.',
        'source' => 'php-sdk-example',
    ]);

    echo json_encode($result, JSON_PRETTY_PRINT | JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES) . PHP_EOL;
} catch (Throwable $error) {
    fwrite(STDERR, 'LostSpam error: ' . $error->getMessage() . PHP_EOL);
    exit(1);
}
