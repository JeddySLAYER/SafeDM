"""Ce que la page révèle quand on l'ouvre à la place de l'utilisateur (couche 3)."""

from __future__ import annotations

import re
from dataclasses import dataclass
from html.parser import HTMLParser
from urllib.parse import urlsplit

from app.services.link_check.brands import brand_mentioned, is_official, registrable
from app.services.link_check.net_guard import FetchResult


@dataclass(frozen=True)
class Finding:
    code: str
    weight: int  # 0-100, contribution au soupçon
    title: str
    detail: str


class _Page(HTMLParser):
    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.title = ""
        self._in_title = False
        self.password_fields = 0
        self.forms: list[str] = []  # action de chaque formulaire
        self.meta_refresh: str | None = None
        self.hidden_iframes = 0
        self.script_chars = 0
        self.text_chars = 0
        self._in_script = False
        self.otp_fields = 0

    def handle_starttag(self, tag, attrs):
        a = {k: (v or "") for k, v in attrs}
        if tag == "title":
            self._in_title = True
        elif tag == "script":
            self._in_script = True
        elif tag == "input":
            kind = a.get("type", "text").lower()
            if kind == "password":
                self.password_fields += 1
            name = (a.get("name", "") + a.get("id", "") + a.get("placeholder", "")).lower()
            if re.search(r"otp|pin|code|codesecret|secret", name) and kind in {"text", "tel", "number", "password"}:
                self.otp_fields += 1
        elif tag == "form":
            self.forms.append(a.get("action", ""))
        elif tag == "meta" and a.get("http-equiv", "").lower() == "refresh":
            self.meta_refresh = a.get("content", "")
        elif tag == "iframe":
            style = a.get("style", "").replace(" ", "").lower()
            if a.get("width") in {"0", "1"} or a.get("height") in {"0", "1"} or "display:none" in style:
                self.hidden_iframes += 1

    def handle_endtag(self, tag):
        if tag == "title":
            self._in_title = False
        elif tag == "script":
            self._in_script = False

    def handle_data(self, data):
        if self._in_title:
            self.title += data
        elif self._in_script:
            self.script_chars += len(data)
        else:
            self.text_chars += len(data.strip())


def inspect_page(requested_url: str, page: FetchResult) -> list[Finding]:
    findings: list[Finding] = []
    final_host = (urlsplit(page.final_url).hostname or "").lower()
    asked_host = (urlsplit(requested_url).hostname or "").lower()

    if page.download:
        findings.append(Finding("DOWNLOAD", 35, "Le lien télécharge un fichier", "Il ne s'ouvre pas comme une page : un fichier installé depuis un lien inconnu peut être dangereux."))
        if page.final_url.lower().split("?")[0].endswith((".apk", ".xapk", ".apks")):
            findings.append(Finding("APK", 40, "Le lien fait installer une application", "Une application installée depuis un lien peut lire vos codes et vider votre compte."))
        return findings

    if registrable(final_host) != registrable(asked_host) and page.redirects:
        findings.append(Finding("REDIRECT_OFFSITE", 15, "Le lien vous envoie ailleurs", f"Il mène finalement vers {registrable(final_host)}."))
    if len(page.redirects) >= 3:
        findings.append(Finding("REDIRECT_CHAIN", 15, "Beaucoup de redirections", f"{len(page.redirects)} sauts avant la page finale : méthode courante pour masquer la destination."))

    parser = _Page()
    try:
        parser.feed(page.body)
    except Exception:  # HTML cassé : on garde ce qui a été lu
        pass
    title = " ".join(parser.title.split())[:120]

    brand = brand_mentioned(title) or brand_mentioned(final_host)
    imitates = brand is not None and not is_official(final_host, brand)

    if parser.password_fields:
        weight = 40 if imitates else 15
        findings.append(Finding("LOGIN_FORM", weight, "La page demande un mot de passe",
                                f"Elle se présente comme {brand}, mais le site n'appartient pas à {brand}." if imitates
                                else "Ne saisissez jamais vos codes sur un site qu'on vous envoie par message."))
    if parser.otp_fields and not parser.password_fields:
        findings.append(Finding("CODE_FORM", 30, "La page demande un code", "Aucun service sérieux ne vous demande votre code secret sur une page web."))
    if imitates and not parser.password_fields and not parser.otp_fields:
        findings.append(Finding("BRAND_TITLE", 25, f"La page se présente comme {brand}", f"Le titre évoque {brand}, mais le site n'est pas le sien."))

    for action in parser.forms:
        target = urlsplit(action).hostname
        if target and registrable(target.lower()) != registrable(final_host):
            findings.append(Finding("FORM_OFFSITE", 35, "Le formulaire envoie vos données ailleurs", f"Ce que vous saisissez partirait vers {registrable(target.lower())}."))
            break
    if parser.meta_refresh and "url=" in parser.meta_refresh.lower():
        findings.append(Finding("META_REFRESH", 10, "La page vous redirige automatiquement", "Elle ne montre rien et vous envoie ailleurs."))
    if parser.hidden_iframes:
        findings.append(Finding("HIDDEN_IFRAME", 25, "Contenu caché dans la page", "Des cadres invisibles chargent d'autres sites à votre insu."))
    if parser.script_chars > 4000 and parser.text_chars < 200:
        findings.append(Finding("EMPTY_SCRIPTED", 10, "Page presque vide qui exécute du code", "Elle affiche très peu de texte mais charge beaucoup de code."))
    if page.status >= 400:
        findings.append(Finding("ERROR_STATUS", 0, "La page ne répond pas normalement", f"Le site a répondu avec l'erreur {page.status}."))
    return findings
