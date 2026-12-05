'use strict';

/** Node.js 18+ SDK for every operation declared in api/openapi.json. */
class LostSpamClient {
    constructor(options = {}) {
        this.apiUrl = (options.apiUrl || 'https://lostspam.com/api/v1').replace(/\/+$/, '');
        this.timeout = options.timeout || 15000;
        this.accessToken = options.accessToken || '';
        this.refreshTokenValue = options.refreshToken || '';
        this.sessionCookie = options.sessionCookie || '';
        this.csrfToken = options.csrfToken || '';
    }

    setTokens(accessToken, refreshToken = '') { this.accessToken = accessToken; if (refreshToken) this.refreshTokenValue = refreshToken; return this; }
    setSession(sessionCookie, csrfToken = '') { this.sessionCookie = sessionCookie; this.csrfToken = csrfToken; return this; }
    getHealth() { return this.request('GET', '/health'); }
    async activateClient(payload) { const result = await this.request('POST', '/auth/activate', {body: payload}); this.storeTokens(result); return result; }
    async refreshToken(refreshToken = '') { const result = await this.request('POST', '/auth/refresh', {body: {refresh_token: refreshToken || this.refreshTokenValue}}); this.storeTokens(result); return result; }
    async revokeCurrentClient() { const result = await this.request('POST', '/auth/revoke', {body: {}, auth: 'access'}); this.accessToken = ''; this.refreshTokenValue = ''; return result; }
    getLicenseStatus() { return this.request('GET', '/license/status', {auth: 'access'}); }
    checkForm(payload) { return this.request('POST', '/form/check', {body: payload, auth: 'access'}); }
    checkEmail(payload) { return this.request('POST', '/email/check', {body: payload, auth: 'access'}); }
    checkAutoScope(payload) { return this.request('POST', '/check', {body: payload, auth: 'access'}); }
    getCacheStats() { return this.request('GET', '/cache/stats', {auth: 'access'}); }
    getSocialSettings() { return this.request('GET', '/social/settings', {auth: 'access'}); }
    updateSocialSettings(payload) { return this.request('PUT', '/social/settings', {body: payload, auth: 'access'}); }
    listSocialRules() { return this.request('GET', '/rules', {auth: 'access'}); }
    createSocialRule(payload) { return this.request('POST', '/rules', {body: payload, auth: 'access'}); }
    deleteSocialRule(ruleId) { return this.request('DELETE', '/rules', {query: {rule_id: ruleId}, auth: 'access'}); }
    createFeedback(payload) { return this.request('POST', '/report', {body: payload, auth: 'access'}); }
    stripeWebhook(rawPayload, signature) { return this.request('POST', '/billing/stripe-webhook', {rawBody: rawPayload, headers: {'Stripe-Signature': signature}}); }
    getBrowserSession() { return this.request('GET', '/auth/session', {auth: 'session'}); }
    getAccount() { return this.request('GET', '/account', {auth: 'session'}); }
    updateAccount(payload) { return this.request('PUT', '/account', {body: payload, auth: 'session-csrf'}); }
    revokeAccountClient(activationId) { return this.request('POST', '/account/activations/revoke', {body: {activation_id: activationId}, auth: 'session-csrf'}); }
    listPlugins() { return this.request('GET', '/plugins'); }
    seedDemo() { return this.request('POST', '/demo/seed', {body: {}}); }

    async request(method, path, options = {}) {
        const query = new URLSearchParams(options.query || {}).toString();
        const url = this.apiUrl + '/' + path.replace(/^\/+/, '') + (query ? `?${query}` : '');
        const headers = {Accept: 'application/json', ...(options.headers || {})};
        let body;
        if (Object.prototype.hasOwnProperty.call(options, 'rawBody')) body = options.rawBody;
        if (Object.prototype.hasOwnProperty.call(options, 'body')) body = JSON.stringify(options.body);
        if (body !== undefined) headers['Content-Type'] = 'application/json';
        if (options.auth === 'access') {
            if (!this.accessToken) throw new Error('LostSpam access token is not set.');
            headers.Authorization = `Bearer ${this.accessToken}`;
        }
        if (options.auth === 'session' || options.auth === 'session-csrf') {
            if (this.sessionCookie) headers.Cookie = `lostspam_session=${this.sessionCookie}`;
        }
        if (options.auth === 'session-csrf') {
            if (!this.csrfToken) throw new Error('LostSpam CSRF token is not set.');
            headers['X-CSRF-Token'] = this.csrfToken;
        }
        const controller = new AbortController();
        const timer = setTimeout(() => controller.abort(), this.timeout);
        try {
            const response = await fetch(url, {method, headers, body, signal: controller.signal});
            const raw = await response.text();
            let data = {};
            try { data = raw ? JSON.parse(raw) : {}; } catch (_) { throw new Error('LostSpam returned invalid JSON.'); }
            if (!response.ok) throw new Error(data.message || data.error || `LostSpam HTTP ${response.status}`);
            return data;
        } finally {
            clearTimeout(timer);
        }
    }

    storeTokens(result) {
        const tokens = result.tokens || result;
        if (tokens.accessToken) this.accessToken = tokens.accessToken;
        if (tokens.refreshToken) this.refreshTokenValue = tokens.refreshToken;
    }
}

module.exports = {LostSpamClient};
