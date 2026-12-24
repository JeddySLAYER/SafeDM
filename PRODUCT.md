# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Grand public en Afrique de l'Ouest, Togo en priorité : des personnes peu techniques qui reçoivent sur WhatsApp, par SMS ou sur Telegram des arnaques Mobile Money (Flooz, T-Money, Moov Money), de faux concours, de fausses offres d'emploi ou d'investissement, et des usurpations d'identité. Elles lisent le français courant et parfois l'anglais. Quand l'application leur parle, c'est le plus souvent pendant qu'elles lisent un message et doivent décider tout de suite s'il faut répondre, cliquer ou payer.

## Product Purpose

SafeDM protège les échanges numériques de l'utilisateur, de la réception d'un message jusqu'à l'ouverture d'un lien. L'application analyse sur le téléphone les notifications autorisées et les contenus partagés, explique pourquoi un contenu est suspect et indique quoi faire. On juge le succès sur deux points : l'utilisateur évite l'arnaque, et il continue de faire confiance aux alertes parce que les fausses alertes restent rares.

## Positioning

Analyse locale d'abord : le contenu des messages ne quitte jamais le téléphone par défaut et la détection fonctionne hors ligne. Les modèles sont améliorés côté serveur et livrés sous forme de mises à jour signées. Les menaces sont pensées pour le contexte local (Mobile Money, opérateurs togolais, français courant).

## Operating Context

- Les alertes arrivent pendant que l'utilisateur est dans une autre app (WhatsApp, Messages). Il lit l'alerte en quelques secondes, souvent d'une main, sur un téléphone Android d'entrée ou de milieu de gamme.
- Sources : notifications via NotificationListenerService, partage Android (Sharesheet) pour un texte ou un lien, lecture de QR codes, analyse de fichiers et d'APK.
- Sans connexion, la protection locale continue de fonctionner. La vérification cloud est facultative et demande un consentement explicite.

## Capabilities and Constraints

- **App actuelle :** React Native/Expo (`safedm-mobile/`) avec des modules natifs Kotlin (listener, extraction de 50 features, TFLite/fastText). Un portage complet en Kotlin + Jetpack Compose est prévu après la refonte UX.
- **Backend :** FastAPI (`safedm-backend/`). **Dashboard d'admin :** React/Vite (`safedm-dashboard/`).
- **Compte :** facultatif. Toute la protection marche sans compte ; le compte sert seulement à signaler et à synchroniser.
- **Navigation décidée :** 4 onglets (Accueil · Alertes · Guide · Réglages) et une action « Vérifier » mise en avant. Il n'y a pas d'onglet Signalements séparé.
- **Limites Android :** certaines notifications ont un contenu masqué (Android 15) ou incomplet, et l'accès direct aux SMS est restreint sur Play. L'app doit toujours dire quelles sources sont réellement protégées.
- **Catégories de menaces :** phishing, smishing, spam, fraude financière, ingénierie sociale, usurpation, URL malveillante, arnaque. La gravité se mesure à part, sur l'échelle sûr · faible · moyen · élevé · critique.
- **Signalements :** chaque signalement passe par l'empreinte chiffrée (`/reports/fingerprint`). Le texte du message n'est jamais envoyé. Aujourd'hui, `createReport()` envoie encore le contenu : c'est à migrer.
- **Apprentissage :** un défi quotidien « Arnaque ou pas ? » avec une série de jours d'entraînement, parce que la recherche montre que la pratique est plus efficace que les conseils.
- **Polices embarquées :** Archivo pour les titres et Inter pour le texte.
- **Migration :** le portage en Kotlin + Jetpack Compose commence une fois la refonte des écrans validée par le propriétaire du produit.
- **Distribution :** Play Store et APK direct, avec deux saveurs de build (`play`, `direct`).
- **Non tranché :** ambition du navigateur sécurisé, module VPN/DNS.

## Brand Commitments

- Nom SafeDM. Logo : loupe noire et points bleus, wordmark « Safe » en noir et « DM » en bleu (`safedm-mobile/src/assets/brand/`). Le logo va toujours sur fond blanc ou transparent.
- Ton « Le Gardien Calme » : on accompagne au lieu d'alarmer, avec des phrases factuelles et la décision en premier. Aucun terme interne (noms de modèles, confiance brute) ne doit apparaître dans l'interface.

## Evidence on Hand

- Logos et icônes : `safedm-mobile/src/assets/brand/`.
- Contenu pédagogique : `safedm-mobile/src/content/guideContent.js`.
- Il n'existe pas encore de métriques réelles de précision ni de taux de faux positifs : n'en invente aucune dans l'interface.

## Product Principles

1. **La décision d'abord :** chaque alerte se lit en une phrase (que faire), puis les raisons, et le score passe en dernier.
2. **Être honnête sur la couverture :** dire ce qui est protégé, ce qui ne l'est pas, et pourquoi.
3. **Moins d'alertes, mieux justifiées :** un doute s'affiche « Incertain », jamais comme une menace.
4. **Vie privée par défaut :** rien ne quitte le téléphone sans une action explicite de l'utilisateur.
5. **Fonctionner hors ligne :** les fonctions essentielles ne dépendent jamais du réseau.

## Accessibility & Inclusion

Public peu technique et téléphones modestes : texte d'au moins 15 sp pour le corps, cibles de 48 dp, contraste AA, l'app doit rester utilisable en grande police (130 %), et les niveaux de risque doivent toujours avoir un libellé texte (jamais seulement une couleur). Vocabulaire simple, sans jargon technique.
