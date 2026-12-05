import json
import urllib.error
import urllib.request


def lostspam(payload):
    """One-function LostSpam form check using only the Python standard library."""
    api_url = "https://lostspam.com/api/v1"
    api_key = "YOUR_ACTIVATION_KEY"
    device_id = "YOUR_STABLE_INSTALLATION_ID"

    def send(path, body, access_token=""):
        headers = {"Content-Type": "application/json"}
        if access_token:
            headers["Authorization"] = "Bearer " + access_token
        request = urllib.request.Request(
            api_url + path,
            data=json.dumps(body, ensure_ascii=False).encode("utf-8"),
            headers=headers,
            method="POST",
        )
        try:
            with urllib.request.urlopen(request, timeout=15) as response:
                return json.loads(response.read().decode("utf-8"))
        except urllib.error.HTTPError as error:
            raw = error.read().decode("utf-8", errors="replace")
            try:
                message = json.loads(raw).get("message") or json.loads(raw).get("error")
            except (ValueError, AttributeError):
                message = raw
            raise RuntimeError(message or "LostSpam HTTP {}".format(error.code)) from error

    activation = send("/auth/activate", {
        "activation_key": api_key,
        "client_type": "custom",
        "client_name": "Python simple integration",
        "device_id": device_id,
        "domain": payload.get("domain", ""),
    })
    token = activation.get("tokens", {}).get("accessToken", "")
    if not token:
        raise RuntimeError("LostSpam activation did not return an access token.")
    return send("/form/check", payload, token)
