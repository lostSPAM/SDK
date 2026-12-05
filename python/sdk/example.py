import json
import uuid

from lostspam import LostSpamClient


client = LostSpamClient()
client.activate_client({
    "activation_key": "YOUR_ACTIVATION_KEY",
    "client_type": "custom",
    "client_name": "Python SDK example",
    "device_id": "YOUR_STABLE_INSTALLATION_ID",
    "domain": "example.com",
})
result = client.check_form({
    "request_id": str(uuid.uuid4()),
    "domain": "example.com",
    "form_id": "contact",
    "fields": {"email": "john@example.com", "message": "Hello from the Python SDK example."},
    "sender_email": "john@example.com",
    "message": "Hello from the Python SDK example.",
    "source": "python-sdk-example",
})
print(json.dumps(result, ensure_ascii=False, indent=2))
