# SafeDM – extension navigateur

Extension Chrome (Manifest V3) qui vérifie **un lien avant de l'ouvrir**. Sans compte, sans suivi de navigation.

## Ce qu'elle fait

- **Fenêtre** : collez un lien (ou partez de l'onglet courant) → verdict, raisons en clair, sources consultées.
- **Clic droit** sur un lien, ou sur un texte sélectionné (ses liens sont extraits, avec ou sans `https://`) → bannière dans la page.
- **Paramètres** : choisir le serveur (développement), effacer les données locales.

## Comment elle conclut (comme l'app Android)

1. **Analyse de l'adresse, hors ligne** (`src/links/local.js`) : adresse déguisée (`@`), numérique, lettres imitées, raccourci, sous-domaines en cascade, imitation de marque, programme à télécharger…
2. **Serveur SafeDM** (`POST /links/check`) : réputation de plusieurs sources (communauté, VirusTotal, Safe Browsing, URLhaus, OpenPhish, âge du domaine) et lecture de la page sans que personne ne l'ouvre.

Règles (`src/links/verdict.js`, testées) : on ne dit jamais « sûr ». « Aucun signal » exige que le serveur ait conclu ainsi **et** que l'adresse n'ait rien de piégé ; sans réponse du serveur : « je ne peux pas confirmer ». Le serveur peut aggraver un verdict local, jamais l'effacer.

## Vie privée et permissions

- Seule l'**adresse** du lien vérifié est envoyée (sans la partie après « # »), sur action de l'utilisateur ; jamais le contenu des pages ni l'historique.
- Permissions : `activeTab` (l'onglet courant, à l'ouverture de la fenêtre ou au clic droit), `scripting` (afficher la bannière à ce moment-là), `contextMenus`, `storage` (adresse du serveur). **Aucun script n'est injecté en permanence dans les pages.**

## Organisation

```
extension/           manifest + icône, recopiés à la racine du paquet
src/shared/          config, storage, permissions d'hôte, appel API
src/links/           extraction, analyse locale, fusion des verdicts, vérification
src/background/      service worker (menus) + bannière injectée (Shadow DOM)
src/popup/           fenêtre         src/options/   paramètres
src/styles/          tokens.css (palette V2) → base.css → popup.css / options.css
tests/               node --test
```

## Développement

```shell
npm install
npm run dev      # reconstruit à chaque changement dans build/
npm test && npm run lint && npm run build
```

`chrome://extensions` → mode développeur → **Charger l'extension non empaquetée** → dossier `build/`. Après une modification, rechargez l'extension.
