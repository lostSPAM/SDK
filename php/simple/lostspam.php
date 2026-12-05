<?php

declare(strict_types=1);

/**
 * One-function LostSpam form check for PHP 7.4 through PHP 8.6.
 * Replace both placeholders before use. Keep this file on the server.
 */
function lostspam(array $payload): array
{
    $apiUrl = 'https://lostspam.com/api/v1';
    $apiKey = 'YOUR_ACTIVATION_KEY';
    $deviceId = 'YOUR_STABLE_INSTALLATION_ID';

    $send = static function (string $url, array $body, array $headers = []): array {
        $curl = curl_init($url);
        if ($curl === false) {
            throw new RuntimeException('Unable to initialize cURL.');
        }
        $json = json_encode($body, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
        if ($json === false) {
            throw new RuntimeException('Unable to encode request JSON.');
        }
        curl_setopt_array($curl, [
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_POST => true,
            CURLOPT_CONNECTTIMEOUT => 5,
            CURLOPT_TIMEOUT => 15,
            CURLOPT_HTTPHEADER => array_merge(['Content-Type: application/json'], $headers),
            CURLOPT_POSTFIELDS => $json,
        ]);
        $responseBody = curl_exec($curl);
        $status = (int)curl_getinfo($curl, CURLINFO_RESPONSE_CODE);
        $error = curl_error($curl);
        // Releasing the last reference closes both PHP 7.4 cURL resources and PHP 8.x CurlHandle objects.
        unset($curl);
        $response = is_string($responseBody) ? json_decode($responseBody, true) : null;
        if ($responseBody === false || $status < 200 || $status >= 300 || !is_array($response)) {
            $message = is_array($response) ? (string)($response['message'] ?? $response['error'] ?? '') : '';
            throw new RuntimeException($message !== '' ? $message : ($error !== '' ? $error : 'LostSpam HTTP ' . $status));
        }
        return $response;
    };

    $activation = $send($apiUrl . '/auth/activate', [
        'activation_key' => $apiKey,
        'client_type' => 'custom',
        'client_name' => 'PHP simple integration',
        'device_id' => $deviceId,
        'domain' => (string)($payload['domain'] ?? ''),
    ]);
    $accessToken = (string)($activation['tokens']['accessToken'] ?? '');
    if ($accessToken === '') {
        throw new RuntimeException('LostSpam activation did not return an access token.');
    }
    return $send($apiUrl . '/form/check', $payload, ['Authorization: Bearer ' . $accessToken]);
}
