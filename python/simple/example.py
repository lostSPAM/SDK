import json
import uuid

from lostspam import lostspam


# Replace both placeholders inside lostspam.py first.
result = lostspam({
    "request_id": str(uuid.uuid4()),
    "domain": "example.com",
    "form_id": "contact",
    "fields": {"email": "john@example.com", "message": "Hello from the Python simple example."},
    "sender_email": "john@example.com",
    "message": "Hello from the Python simple example.",
    "source": "python-simple-example",
})
print(json.dumps(result, ensure_ascii=False, indent=2))
