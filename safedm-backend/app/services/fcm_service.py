"""Notifications push via Firebase Cloud Messaging (API HTTP v1).

Choix de conception :
- on écrit à un *sujet* (« news »), pas à des appareils : le serveur ne stocke aucun jeton, donc
  ne sait pas qui a quel téléphone ;
- le message est un simple signal (`type=news`) sans titre ni texte : l'app relève alors les
  actualités elle-même. Google ne voit jamais le contenu des actualités.
- Si FCM n'est pas configuré ou échoue, la publication continue : l'app relève toutes les 6 h.
"""

from __future__ import annotations

import base64
import json
import logging
import threading
import time
from enum import Enum

import httpx
from jose import jwt

from app.core.config import Settings, get_settings

logger = logging.getLogger(__name__)
_SCOPE = "https://www.googleapis.com/auth/firebase.messaging"
_TOKEN_URL = "https://oauth2.googleapis.com/token"


class PushStatus(str, Enum):
    SENT = "sent"
    NOT_CONFIGURED = "not_configured"
    FAILED = "failed"


class FcmService:
    _lock = threading.Lock()
    _token: tuple[str, float] | None = None

    def __init__(self, settings: Settings | None = None, client: httpx.Client | None = None):
        self.settings = settings or get_settings()
        self._client = client

    def _account(self) -> dict | None:
        raw = self.settings.fcm_service_account_json_b64.strip()
        if not raw:
            return None
        try:
            account = json.loads(base64.b64decode(raw))
        except (ValueError, json.JSONDecodeError):
            logger.error("fcm_service_account_json_b64 illisible")
            return None
        return account if {"project_id", "client_email", "private_key"} <= account.keys() else None

    def enabled(self) -> bool:
        return self._account() is not None

    def _access_token(self, account: dict, client: httpx.Client) -> str:
        with self._lock:
            cached = FcmService._token
            if cached and cached[1] - time.time() > 60:
                return cached[0]
            now = int(time.time())
            assertion = jwt.encode(
                {"iss": account["client_email"], "scope": _SCOPE, "aud": _TOKEN_URL, "iat": now, "exp": now + 3600},
                account["private_key"],
                algorithm="RS256",
            )
            r = client.post(_TOKEN_URL, data={"grant_type": "urn:ietf:params:oauth:grant-type:jwt-bearer", "assertion": assertion})
            r.raise_for_status()
            body = r.json()
            FcmService._token = (body["access_token"], time.time() + int(body.get("expires_in", 3600)))
            return body["access_token"]

    def notify_news(self, bulletin_id: int, urgent: bool) -> PushStatus:
        account = self._account()
        if account is None:
            return PushStatus.NOT_CONFIGURED
        message = {
            "message": {
                "topic": self.settings.fcm_news_topic,
                "data": {"type": "news", "id": str(bulletin_id), "urgent": "1" if urgent else "0"},
                "android": {"priority": "HIGH" if urgent else "NORMAL", "ttl": "86400s"},
            }
        }
        own = self._client is None
        client = self._client or httpx.Client(timeout=10)
        try:
            token = self._access_token(account, client)
            r = client.post(
                f"https://fcm.googleapis.com/v1/projects/{account['project_id']}/messages:send",
                json=message,
                headers={"Authorization": f"Bearer {token}"},
            )
            if r.status_code == 401:
                FcmService._token = None
            if r.status_code >= 400:
                logger.error("fcm_send_failed status=%s", r.status_code)
                return PushStatus.FAILED
            return PushStatus.SENT
        except (httpx.HTTPError, KeyError, ValueError):
            logger.exception("fcm_send_error")
            return PushStatus.FAILED
        finally:
            if own:
                client.close()
