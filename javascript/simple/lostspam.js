/**
 * One-function LostSpam form check.
 * A browser exposes embedded secrets to visitors; use this only in trusted code,
 * or call a server-side integration instead.
 */
export async function lostspam(payload) {
    const apiUrl = 'https://lostspam.com/api/v1';
    const apiKey = 'YOUR_ACTIVATION_KEY';
    const deviceId = 'YOUR_STABLE_INSTALLATION_ID';
    const send = async (path, body, accessToken = '') => {
        const headers = {'Content-Type': 'application/json'};
        if (accessToken) headers.Authorization = `Bearer ${accessToken}`;
        const response = await fetch(apiUrl + path, {method: 'POST', headers, body: JSON.stringify(body)});
        const data = await response.json().catch(() => ({}));
        if (!response.ok) throw new Error(data.message || data.error || `LostSpam HTTP ${response.status}`);
        return data;
    };
    const activation = await send('/auth/activate', {
        activation_key: apiKey,
        client_type: 'custom',
        client_name: 'JavaScript simple integration',
        device_id: deviceId,
        domain: payload.domain || ''
    });
    const token = activation.tokens && activation.tokens.accessToken;
    if (!token) throw new Error('LostSpam activation did not return an access token.');
    return send('/form/check', payload, token);
}
