import pytest

from app.schemas.link_check import LinkSource, LinkVerdict, SourceStatus
from app.services.link_check import net_guard, page_inspector
from app.services.link_check.service import decide


def src(name, status):
    return LinkSource(name=name, status=status)


def page(body, final="https://flooz-secure.verif-tg.com/login", redirects=(), status=200):
    return net_guard.FetchResult(final, status, "text/html", body, list(redirects))


@pytest.mark.parametrize("ip,expected", [
    ("127.0.0.1", False), ("10.1.2.3", False), ("169.254.169.254", False), ("192.168.0.1", False),
    ("::1", False), ("::ffff:127.0.0.1", False), ("100.64.0.1", False), ("8.8.8.8", True), ("not-an-ip", False),
])
def test_only_public_addresses_are_allowed(ip, expected):
    assert net_guard.is_public_ip(ip) is expected


@pytest.mark.parametrize("url", [
    "http://localhost/", "http://127.0.0.1/", "http://169.254.169.254/latest/meta-data",
    "http://[::1]/", "ftp://example.com/", "http://example.com:8080/", "https://user:pw@example.com/",
])
def test_internal_or_odd_targets_are_refused(url):
    with pytest.raises(net_guard.BlockedTarget):
        net_guard.fetch(url)


def test_a_known_bad_source_is_enough_to_block():
    verdict, confidence = decide([src("URLhaus", SourceStatus.MALICIOUS), src("VirusTotal", SourceStatus.CLEAN)], [], True)
    assert verdict == LinkVerdict.DANGEROUS and confidence >= 90


def test_no_signal_needs_two_answers_and_a_page():
    two_clean = [src("a", SourceStatus.CLEAN), src("b", SourceStatus.CLEAN)]
    assert decide(two_clean, [], True)[0] == LinkVerdict.NO_SIGNAL
    assert decide(two_clean, [], False)[0] == LinkVerdict.UNKNOWN  # page illisible : on ne conclut pas
    assert decide([src("a", SourceStatus.CLEAN), src("b", SourceStatus.UNAVAILABLE)], [], True)[0] == LinkVerdict.UNKNOWN


def test_everything_down_is_unknown_never_safe():
    verdict, _ = decide([src("a", SourceStatus.UNAVAILABLE)] * 3, [], False)
    assert verdict == LinkVerdict.UNKNOWN


def test_fake_login_page_imitating_a_brand_is_dangerous():
    html = "<html><title>Flooz - Connexion</title><form action='https://collecte.example.net/x'><input type=password></form></html>"
    findings = page_inspector.inspect_page("https://bit.ly/x", page(html, redirects=["https://flooz-secure.verif-tg.com/login"]))
    codes = {f.code for f in findings}
    assert {"LOGIN_FORM", "FORM_OFFSITE"} <= codes
    assert decide([], findings, True)[0] == LinkVerdict.DANGEROUS


def test_official_login_page_is_not_flagged_as_impersonation():
    html = "<html><title>PayPal</title><form action='/signin'><input type=password></form></html>"
    findings = page_inspector.inspect_page("https://www.paypal.com/signin", page(html, final="https://www.paypal.com/signin"))
    assert {f.code for f in findings} == {"LOGIN_FORM"}
    assert findings[0].weight < 30


def test_apk_download_is_flagged():
    result = net_guard.FetchResult("https://x.example/app.apk", 200, "application/vnd.android.package-archive", "", download=True)
    assert "APK" in {f.code for f in page_inspector.inspect_page("https://x.example/app.apk", result)}


def test_internal_hosts_never_leave_the_server():
    from app.services.link_check.service import _is_internal
    for host in ("localhost", "127.0.0.1", "10.0.0.2", "printer.local", "[::1]", "intranet"):
        assert _is_internal(host), host
    for host in ("example.com", "8.8.8.8", "flooz-secure.verif-tg.com"):
        assert not _is_internal(host), host


def test_cache_keeps_case_sensitive_short_links_apart():
    from app.services.link_check.service import cache_key

    assert cache_key("https://bit.ly/AbC") != cache_key("https://bit.ly/abc")
    assert cache_key("HTTPS://Bit.LY/AbC/#x") == cache_key("https://bit.ly/AbC")


def test_brand_names_match_whole_words_when_ordinary():
    from app.services.link_check.brands import brand_mentioned

    for host in ("flooz-secure.verif-tg.com", "moneyflooz.example.com", "orange-money.verif.net", "whatsapp-verify.xyz"):
        assert brand_mentioned(host), host
    for host in ("pineapple.com", "lorangerie.fr", "microwave.net", "republicoftogo.com"):
        assert brand_mentioned(host) is None, host
