import json
import urllib.error
import urllib.parse
import urllib.request


class LostSpamClient:
    """Standard-library client for every operation declared in api/openapi.json."""

    def __init__(self, api_url="https://lostspam.com/api/v1", timeout=15):
        self.api_url = api_url.rstrip("/")
        self.timeout = max(1, timeout)
        self.access_token = ""
        self.refresh_token_value = ""
        self.session_cookie = ""
        self.csrf_token = ""

    def set_tokens(self, access_token, refresh_token=""):
        self.access_token = access_token
        if refresh_token:
            self.refresh_token_value = refresh_token
        return self

    def set_session(self, session_cookie, csrf_token=""):
        self.session_cookie = session_cookie
        self.csrf_token = csrf_token
        return self

    def get_health(self): return self.request("GET", "/health")

    def activate_client(self, payload):
        result = self.request("POST", "/auth/activate", payload)
        self._store_tokens(result)
        return result

    def refresh_token(self, refresh_token=""):
        result = self.request("POST", "/auth/refresh", {"refresh_token": refresh_token or self.refresh_token_value})
        self._store_tokens(result)
        return result

    def revoke_current_client(self):
        result = self.request("POST", "/auth/revoke", {}, auth="access")
        self.access_token = ""
        self.refresh_token_value = ""
        return result

    def get_license_status(self): return self.request("GET", "/license/status", auth="access")
    def check_form(self, payload): return self.request("POST", "/form/check", payload, auth="access")
    def check_email(self, payload): return self.request("POST", "/email/check", payload, auth="access")
    def check_auto_scope(self, payload): return self.request("POST", "/check", payload, auth="access")
    def get_cache_stats(self): return self.request("GET", "/cache/stats", auth="access")
    def get_social_settings(self): return self.request("GET", "/social/settings", auth="access")
    def update_social_settings(self, payload): return self.request("PUT", "/social/settings", payload, auth="access")
    def list_social_rules(self): return self.request("GET", "/rules", auth="access")
    def create_social_rule(self, payload): return self.request("POST", "/rules", payload, auth="access")
    def delete_social_rule(self, rule_id): return self.request("DELETE", "/rules", query={"rule_id": rule_id}, auth="access")
    def create_feedback(self, payload): return self.request("POST", "/report", payload, auth="access")

    def stripe_webhook(self, raw_payload, signature):
        return self.request("POST", "/billing/stripe-webhook", raw_body=raw_payload, headers={"Stripe-Signature": signature})

    def get_browser_session(self): return self.request("GET", "/auth/session", auth="session")
    def get_account(self): return self.request("GET", "/account", auth="session")
    def update_account(self, payload): return self.request("PUT", "/account", payload, auth="session-csrf")
    def revoke_account_client(self, activation_id):
        return self.request("POST", "/account/activations/revoke", {"activation_id": activation_id}, auth="session-csrf")
    def list_plugins(self): return self.request("GET", "/plugins")
    def seed_demo(self): return self.request("POST", "/demo/seed", {})

    def request(self, method, path, payload=None, query=None, headers=None, auth="none", raw_body=None):
        url = self.api_url + "/" + path.lstrip("/")
        if query:
            url += "?" + urllib.parse.urlencode(query)
        request_headers = {"Accept": "application/json"}
        request_headers.update(headers or {})
        body = raw_body.encode("utf-8") if isinstance(raw_body, str) else raw_body
        if payload is not None:
            body = json.dumps(payload, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
        if body is not None:
            request_headers["Content-Type"] = "application/json"
        if auth == "access":
            if not self.access_token:
                raise RuntimeError("LostSpam access token is not set.")
            request_headers["Authorization"] = "Bearer " + self.access_token
        if auth in ("session", "session-csrf") and self.session_cookie:
            request_headers["Cookie"] = "lostspam_session=" + self.session_cookie
        if auth == "session-csrf":
            if not self.csrf_token:
                raise RuntimeError("LostSpam CSRF token is not set.")
            request_headers["X-CSRF-Token"] = self.csrf_token
        request = urllib.request.Request(url, data=body, headers=request_headers, method=method.upper())
        try:
            with urllib.request.urlopen(request, timeout=self.timeout) as response:
                raw = response.read().decode("utf-8")
        except urllib.error.HTTPError as error:
            raw = error.read().decode("utf-8", errors="replace")
            try:
                parsed = json.loads(raw)
                message = parsed.get("message") or parsed.get("error")
            except (ValueError, AttributeError):
                message = raw
            raise RuntimeError(message or "LostSpam HTTP {}".format(error.code)) from error
        try:
            return json.loads(raw) if raw else {}
        except ValueError as error:
            raise RuntimeError("LostSpam returned invalid JSON.") from error

    def _store_tokens(self, result):
        tokens = result.get("tokens", result)
        self.access_token = tokens.get("accessToken", self.access_token)
        self.refresh_token_value = tokens.get("refreshToken", self.refresh_token_value)
