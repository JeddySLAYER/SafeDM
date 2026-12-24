import base64
import json

import httpx
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import rsa

from app.core.config import Settings
from app.services.fcm_service import FcmService, PushStatus


def _account_b64() -> str:
    key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    pem = key.private_bytes(serialization.Encoding.PEM, serialization.PrivateFormat.PKCS8, serialization.NoEncryption()).decode()
    return base64.b64encode(json.dumps({"project_id": "demo", "client_email": "sa@demo.iam.gserviceaccount.com", "private_key": pem}).encode()).decode()


def test_push_is_off_without_credentials():
    assert FcmService(Settings(fcm_service_account_json_b64="")).notify_news(1, False) == PushStatus.NOT_CONFIGURED


def test_unreadable_credentials_are_not_configured():
    assert FcmService(Settings(fcm_service_account_json_b64="@@@")).notify_news(1, False) == PushStatus.NOT_CONFIGURED


def test_message_goes_to_the_topic_and_carries_no_text():
    FcmService._token = None
    seen = {}

    def handler(request: httpx.Request) -> httpx.Response:
        if request.url.host == "oauth2.googleapis.com":
            return httpx.Response(200, json={"access_token": "tok", "expires_in": 3600})
        seen["url"], seen["auth"], seen["body"] = str(request.url), request.headers["authorization"], json.loads(request.content)
        return httpx.Response(200, json={"name": "projects/demo/messages/1"})

    client = httpx.Client(transport=httpx.MockTransport(handler))
    status = FcmService(Settings(fcm_service_account_json_b64=_account_b64()), client).notify_news(42, urgent=True)
    assert status == PushStatus.SENT
    assert seen["url"].endswith("/projects/demo/messages:send") and seen["auth"] == "Bearer tok"
    message = seen["body"]["message"]
    assert message["topic"] == "news" and message["android"]["priority"] == "HIGH"
    assert message["data"] == {"type": "news", "id": "42", "urgent": "1"}  # aucun titre, aucun texte


def test_fcm_failure_is_reported_not_raised():
    FcmService._token = None
    client = httpx.Client(transport=httpx.MockTransport(lambda r: httpx.Response(200, json={"access_token": "t", "expires_in": 3600}) if r.url.host == "oauth2.googleapis.com" else httpx.Response(403)))
    assert FcmService(Settings(fcm_service_account_json_b64=_account_b64()), client).notify_news(1, False) == PushStatus.FAILED
