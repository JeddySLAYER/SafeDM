import httpx
import pytest
from pydantic import ValidationError

from app.core.config import Settings
from app.schemas.file_check import FileCheckRequest
from app.schemas.link_check import LinkVerdict, SourceStatus
from app.services.file_check import service as svc

H = "ab" * 32


def test_only_a_sha256_is_accepted():
    assert FileCheckRequest(sha256=H.upper()).sha256 == H
    for bad in ("short", "z" * 64, "ab" * 33):
        with pytest.raises(ValidationError):
            FileCheckRequest(sha256=bad)


def test_virustotal_file_states():
    def run(status, body=None):
        client = httpx.Client(transport=httpx.MockTransport(lambda r: httpx.Response(status, json=body or {})))
        return svc.virustotal_file(Settings(virustotal_api_key="k"), H, client).status

    def stats(m, s, h):
        return {"data": {"attributes": {"last_analysis_stats": {"malicious": m, "suspicious": s, "harmless": h}}}}

    assert run(200, stats(12, 0, 50)) == SourceStatus.MALICIOUS
    assert run(200, stats(1, 0, 60)) == SourceStatus.SUSPICIOUS  # un seul moteur : méfiance, pas condamnation
    assert run(200, stats(0, 0, 60)) == SourceStatus.CLEAN
    assert run(404) == SourceStatus.UNAVAILABLE  # jamais vu ≠ sûr


def test_a_personal_file_is_unknown_not_safe(monkeypatch):
    monkeypatch.setattr(svc, "catalog_source", lambda s, h: svc.LinkSource(name="Catalogue SafeDM", status=SourceStatus.CLEAN))
    monkeypatch.setattr(svc, "virustotal_file", lambda s, h, client=None: svc.LinkSource(name="VirusTotal", status=SourceStatus.UNAVAILABLE, detail="fichier jamais analysé"))
    monkeypatch.setattr(svc, "malware_bazaar", lambda s, h, client=None: svc.LinkSource(name="MalwareBazaar", status=SourceStatus.UNAVAILABLE))
    assert svc.FileCheckService(Settings()).check(H).verdict == LinkVerdict.UNKNOWN


def test_known_bad_hash_in_catalog_blocks(monkeypatch):
    monkeypatch.setattr(svc, "catalog_source", lambda s, h: svc.LinkSource(name="Catalogue SafeDM", status=SourceStatus.MALICIOUS, detail="faux Flooz.apk"))
    monkeypatch.setattr(svc, "virustotal_file", lambda s, h, client=None: svc.LinkSource(name="VirusTotal", status=SourceStatus.UNAVAILABLE))
    monkeypatch.setattr(svc, "malware_bazaar", lambda s, h, client=None: svc.LinkSource(name="MalwareBazaar", status=SourceStatus.UNAVAILABLE))
    result = svc.FileCheckService(Settings()).check(H)
    assert result.verdict == LinkVerdict.DANGEROUS and result.reasons[0].detail == "faux Flooz.apk"
