import assert from "node:assert";
import { test } from "node:test";
import { extractLinks, normalizeUrl } from "../src/links/extract.js";
import { inspectLocally } from "../src/links/local.js";
import { localVerdict, mergeVerdicts, Verdict } from "../src/links/verdict.js";

const none = { score: 0, reasons: [] };

test("extraction des liens d'un texte", () => {
  const links = extractLinks("Cliquez ici : https://flooz-secure.verif-tg.com/login, ou www.bit.ly/abc! Merci. https://flooz-secure.verif-tg.com/login");
  assert.deepEqual(links, ["https://flooz-secure.verif-tg.com/login", "www.bit.ly/abc"]);
  assert.equal(normalizeUrl("www.bit.ly/abc"), "https://www.bit.ly/abc");
  assert.equal(normalizeUrl("javascript:alert(1)"), null);
  assert.equal(normalizeUrl("ftp://x.org"), null);
});

test("l'adresse déguisée, numérique et imitée est repérée", () => {
  const codes = (u) => inspectLocally(u).reasons.map((r) => r.code);
  assert.ok(codes("https://www.google.com@evil.example/login").includes("DECEPTIVE_URL"));
  assert.ok(codes("http://192.168.4.2/pay").includes("IP_HOST"));
  assert.ok(codes("https://flooz-secure.verif-tg.com/login").includes("BRAND_LOOKALIKE"));
  assert.ok(codes("https://a.b.c.d.example.com/").includes("DEEP_SUBDOMAIN"));
  assert.ok(codes("https://x.example.org/app.apk").includes("EXECUTABLE"));
  assert.deepEqual(codes("https://www.wikipedia.org/wiki/Togo"), []);
});

test("un site officiel ou sans rapport n'est jamais suspect", () => {
  for (const url of [
    "https://www.orange.com/fr", "https://www.moov-africa.tg/login", "https://www.ubagroup.com/login", "https://accounts.google.com/signin",
    "https://dashboard.stripe.com/login", "https://cuba-travel.com/compte", "https://www.pineapple.com/account", "https://www.republicoftogo.com/societe", "https://julia.com/recettes",
    "https://shop.example.com.gh/",
  ]) assert.equal(localVerdict(inspectLocally(url).score), null, url);
});

test("les imitations de marque sont suspectes, même sur le nom exact", () => {
  for (const url of ["https://orange.xyz/", "https://paypal.tk/", "https://flooz.top/", "https://whatsap.com/", "https://faceb00k-video.com/watch", "https://jumla-livraison.com/"]) {
    assert.ok(localVerdict(inspectLocally(url).score), url);
  }
});

test("liens sans https:// dans un texte sélectionné, sans prendre les noms ni les e-mails", () => {
  assert.deepEqual(extractLinks("Allez sur flooz-secure.verif-tg.com/login ou bit.ly/abc. Merci M.Koffi, moi@exemple.com"), ["flooz-secure.verif-tg.com/login", "bit.ly/abc"]);
});

test("sans réponse du serveur : jamais « aucun signal »", () => {
  const r = mergeVerdicts({ local: none, online: null, onlineError: "hors ligne" });
  assert.equal(r.verdict, Verdict.UNKNOWN);
  assert.match(r.headline, /injoignable/);
});

test("le serveur peut aggraver, jamais effacer un piège local", () => {
  const local = inspectLocally("https://www.google.com@evil.example/login");
  const clean = mergeVerdicts({ local, online: { verdict: "NO_SIGNAL", reasons: [], sources: [] } });
  assert.notEqual(clean.verdict, Verdict.NO_SIGNAL);
  const bad = mergeVerdicts({ local: none, online: { verdict: "DANGEROUS", reasons: [{ code: "X", title: "t", detail: "d", weight: 50 }], sources: [] } });
  assert.equal(bad.verdict, Verdict.DANGEROUS);
});

test("aucun signal du serveur + adresse propre = aucun signal", () => {
  const r = mergeVerdicts({ local: none, online: { verdict: "NO_SIGNAL", reasons: [], sources: [{ name: "VirusTotal", status: "CLEAN" }], confidence: 80 } });
  assert.equal(r.verdict, Verdict.NO_SIGNAL);
  assert.equal(r.sources.length, 2);
});
