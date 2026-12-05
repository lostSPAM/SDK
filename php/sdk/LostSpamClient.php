<?php

declare(strict_types=1);

/** PHP 7.4-8.6 client for every operation declared in api/openapi.json. */
final class LostSpamClient
{
    private string $apiUrl;
    private string $accessToken;
    private string $refreshToken;
    private string $sessionCookie;
    private string $csrfToken;
    private int $timeout;

    public function __construct(string $apiUrl = 'https://lostspam.com/api/v1', int $timeout = 15)
    {
        $this->apiUrl = rtrim($apiUrl, '/');
        $this->timeout = max(1, $timeout);
        $this->accessToken = '';
        $this->refreshToken = '';
        $this->sessionCookie = '';
        $this->csrfToken = '';
    }

    public function setTokens(string $accessToken, string $refreshToken = ''): self
    {
        $this->accessToken = $accessToken;
        if ($refreshToken !== '') {
            $this->refreshToken = $refreshToken;
        }
        return $this;
    }

    public function setSession(string $sessionCookie, string $csrfToken = ''): self
    {
        $this->sessionCookie = $sessionCookie;
        $this->csrfToken = $csrfToken;
        return $this;
    }

    public function getHealth(): array { return $this->request('GET', '/health'); }

    public function activateClient(array $payload): array
    {
        $result = $this->request('POST', '/auth/activate', $payload);
        $this->storeTokens($result);
        return $result;
    }

    public function refreshToken(string $refreshToken = ''): array
    {
        $token = $refreshToken !== '' ? $refreshToken : $this->refreshToken;
        $result = $this->request('POST', '/auth/refresh', ['refresh_token' => $token]);
        $this->storeTokens($result);
        return $result;
    }

    public function revokeCurrentClient(): array
    {
        $result = $this->request('POST', '/auth/revoke', [], [], [], 'access');
        $this->accessToken = '';
        $this->refreshToken = '';
        return $result;
    }

    public function getLicenseStatus(): array { return $this->request('GET', '/license/status', null, [], [], 'access'); }
    public function checkForm(array $payload): array { return $this->request('POST', '/form/check', $payload, [], [], 'access'); }
    public function checkEmail(array $payload): array { return $this->request('POST', '/email/check', $payload, [], [], 'access'); }
    public function checkAutoScope(array $payload): array { return $this->request('POST', '/check', $payload, [], [], 'access'); }
    public function getCacheStats(): array { return $this->request('GET', '/cache/stats', null, [], [], 'access'); }
    public function getSocialSettings(): array { return $this->request('GET', '/social/settings', null, [], [], 'access'); }
    public function updateSocialSettings(array $payload): array { return $this->request('PUT', '/social/settings', $payload, [], [], 'access'); }
    public function listSocialRules(): array { return $this->request('GET', '/rules', null, [], [], 'access'); }
    public function createSocialRule(array $payload): array { return $this->request('POST', '/rules', $payload, [], [], 'access'); }
    public function deleteSocialRule(string $ruleId): array { return $this->request('DELETE', '/rules', null, ['rule_id' => $ruleId], [], 'access'); }
    public function createFeedback(array $payload): array { return $this->request('POST', '/report', $payload, [], [], 'access'); }

    public function stripeWebhook(string $rawPayload, string $signature): array
    {
        return $this->send('POST', '/billing/stripe-webhook', $rawPayload, [], ['Stripe-Signature: ' . $signature], 'none');
    }

    public function getBrowserSession(): array { return $this->request('GET', '/auth/session', null, [], [], 'session'); }
    public function getAccount(): array { return $this->request('GET', '/account', null, [], [], 'session'); }
    public function updateAccount(array $payload): array { return $this->request('PUT', '/account', $payload, [], [], 'session-csrf'); }
    public function revokeAccountClient(string $activationId): array { return $this->request('POST', '/account/activations/revoke', ['activation_id' => $activationId], [], [], 'session-csrf'); }
    public function listPlugins(): array { return $this->request('GET', '/plugins'); }
    public function seedDemo(): array { return $this->request('POST', '/demo/seed', []); }

    /** Low-level JSON request for forward-compatible API routes. */
    public function request(string $method, string $path, ?array $payload = null, array $query = [], array $headers = [], string $auth = 'none'): array
    {
        $json = null;
        if ($payload !== null) {
            $json = json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
            if ($json === false) {
                throw new RuntimeException('Unable to encode LostSpam request.');
            }
        }
        return $this->send($method, $path, $json, $query, $headers, $auth);
    }

    private function send(string $method, string $path, ?string $body, array $query, array $headers, string $auth): array
    {
        $url = $this->apiUrl . '/' . ltrim($path, '/');
        if ($query) {
            $url .= '?' . http_build_query($query, '', '&', PHP_QUERY_RFC3986);
        }
        $requestHeaders = array_merge(['Accept: application/json'], $headers);
        if ($body !== null) {
            $requestHeaders[] = 'Content-Type: application/json';
        }
        if ($auth === 'access') {
            if ($this->accessToken === '') throw new RuntimeException('LostSpam access token is not set.');
            $requestHeaders[] = 'Authorization: Bearer ' . $this->accessToken;
        }
        if ($auth === 'session' || $auth === 'session-csrf') {
            if ($this->sessionCookie !== '') $requestHeaders[] = 'Cookie: lostspam_session=' . $this->sessionCookie;
        }
        if ($auth === 'session-csrf') {
            if ($this->csrfToken === '') throw new RuntimeException('LostSpam CSRF token is not set.');
            $requestHeaders[] = 'X-CSRF-Token: ' . $this->csrfToken;
        }
        $curl = curl_init($url);
        if ($curl === false) throw new RuntimeException('Unable to initialize cURL.');
        curl_setopt_array($curl, [
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_CUSTOMREQUEST => strtoupper($method),
            CURLOPT_CONNECTTIMEOUT => min(5, $this->timeout),
            CURLOPT_TIMEOUT => $this->timeout,
            CURLOPT_HTTPHEADER => $requestHeaders,
        ]);
        if ($body !== null) curl_setopt($curl, CURLOPT_POSTFIELDS, $body);
        $raw = curl_exec($curl);
        $status = (int)curl_getinfo($curl, CURLINFO_RESPONSE_CODE);
        $curlError = curl_error($curl);
        // Works with PHP 7.4 cURL resources and PHP 8.x CurlHandle objects without deprecated close calls.
        unset($curl);
        $result = is_string($raw) && $raw !== '' ? json_decode($raw, true) : [];
        if ($raw === false || $status < 200 || $status >= 300 || !is_array($result)) {
            $message = is_array($result) ? (string)($result['message'] ?? $result['error'] ?? '') : '';
            throw new RuntimeException($message !== '' ? $message : ($curlError !== '' ? $curlError : 'LostSpam HTTP ' . $status));
        }
        return $result;
    }

    private function storeTokens(array $result): void
    {
        $tokens = isset($result['tokens']) && is_array($result['tokens']) ? $result['tokens'] : $result;
        if (!empty($tokens['accessToken'])) $this->accessToken = (string)$tokens['accessToken'];
        if (!empty($tokens['refreshToken'])) $this->refreshToken = (string)$tokens['refreshToken'];
    }
}
