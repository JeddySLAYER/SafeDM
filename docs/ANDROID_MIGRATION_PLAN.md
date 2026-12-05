# SafeDM Android : plan de migration vers Kotlin et Jetpack Compose

> Statut : proposé le 2026-12-04, après validation des 24 écrans de la refonte V2.
> Sources de vérité : `PRODUCT.md` (produit), `DESIGN.md` (design system V2), canevas Claude Design (écrans).

## 0. Objectifs et règles du jeu

1. **Parité d'abord, nouveautés ensuite.** La nouvelle app reprend toutes les fonctions de `safedm-mobile`, avec le design V2.
2. **Pouvoir faire évoluer l'app sans tout casser.** Ajouter une application surveillée, un détecteur, un canal de notification ou un écran se fait en **un seul endroit**, sans toucher le reste.
3. **Aucune valeur de design en dur.** Pas de couleur, taille ou rayon en dur hors de `core:designsystem`. Une règle de lint bloque `Color(0x…)` partout ailleurs.
4. **Composants réutilisables.** Un écran assemble des composants du design system ; il ne dessine pas ses propres boutons.
5. **La vie privée garantie par la structure du code.** Le texte des messages ne sort jamais du module `engine` ni de la base locale chiffrée. Les modules réseau ne peuvent pas y accéder (règle de dépendance).
6. **L'app React Native reste publiée** jusqu'à la parité. La nouvelle app garde le **même `applicationId` (`com.safedmmobile`) et la même clé de signature**, ce qui permet une mise à jour normale par-dessus l'ancienne version.

## 1. Stack retenue

| Besoin | Choix | Pourquoi |
|---|---|---|
| Langage | Kotlin 2.x (plugin compilateur Compose) | Standard actuel |
| UI | Jetpack Compose + Material 3 (BOM) | Écrans V2 pensés en M3 |
| Navigation | Navigation Compose, routes typées `@Serializable` | Deep links depuis les notifications, sûreté de type |
| Architecture | Clean Architecture légère + MVVM + flux unidirectionnel (UDF) | Testable et prévisible |
| Injection de dépendances | Hilt | Multibindings pour brancher détecteurs et sources (voir §6) |
| Async | Coroutines + Flow | État réactif, file d'analyse |
| Base locale | Room + SQLCipher (clé protégée par Android Keystore) | Corrige l'historique stocké en clair (AsyncStorage) |
| Préférences | DataStore (Preferences) | Typé, sans `SharedPreferences` |
| Secrets et jetons | Android Keystore (AES-GCM) | Jetons d'authentification chiffrés |
| Réseau | Retrofit + OkHttp + kotlinx.serialization | Contrats `/api/v1` inchangés |
| IA locale | LiteRT, plus le runtime fastText existant | Reprise de `LocalThreatModel.kt` et `FastTextRuntime.kt` |
| Tâches différées | WorkManager | Modèles, règles, synchronisation, digest. **Jamais pour la surveillance temps réel** |
| Images | Coil 3 | Icônes d'applications |
| Qualité | detekt + ktlint + Android Lint (règles maison) | Garde-fous automatiques |
| Tests | JUnit5, Turbine, MockK, Compose UI Test, Roborazzi (captures d'écran) | Les composants sont verrouillés par des captures |
| SDK | `minSdk 24`, `compileSdk 37`, `targetSdk 36` | AndroidX récent exige compileSdk 37 ; Play impose targetSdk 36 depuis août 2026 |

Les versions sont centralisées dans `gradle/libs.versions.toml` et toujours prises sur la dernière version stable au moment de l'étape 1.

## 2. Arborescence

Projet Gradle multi-modules dans `safedm-android/`, à côté de `safedm-mobile/` :

```
safedm-android/
├── app/                              # Assemblage : Application, MainActivity, NavHost, thème racine
├── build-logic/                      # Plugins de convention Gradle (config partagée)
│   └── convention/
│       ├── AndroidApplicationConventionPlugin.kt
│       ├── AndroidLibraryConventionPlugin.kt
│       ├── AndroidComposeConventionPlugin.kt
│       ├── AndroidFeatureConventionPlugin.kt   # feature = library + compose + hilt + navigation
│       └── AndroidHiltConventionPlugin.kt
├── gradle/libs.versions.toml
│
├── core/
│   ├── designsystem/                 # Tokens + thème + composants. Aucune logique métier
│   │   ├── token/                    # ColorTokens, TypeTokens, ShapeTokens, SpacingTokens, MotionTokens
│   │   ├── theme/                    # SafeDmTheme, ColorScheme M3, CompositionLocals
│   │   ├── component/                # SafeDmButton, Capsule, IconDisc, RiskBadge… (voir §3.4)
│   │   └── icon/                     # SafeDmIcons (vecteurs au trait de 2 dp)
│   ├── ui/                           # Composants qui connaissent le domaine : AlertRow, VerdictHeader, ReasonList
│   ├── model/                        # Modèles purs Kotlin : ThreatAssessment, Alert, Severity, Source…
│   ├── common/                       # Dispatchers, Result, horloge, journalisation
│   ├── domain/                       # Interfaces de repositories + cas d'usage partagés
│   ├── data/                         # Implémentations des repositories (assemble database, datastore et network)
│   ├── database/                     # Room + SQLCipher, DAO, migrations
│   ├── datastore/                    # Préférences Proto (consentements, sources, masquage…)
│   ├── network/                      # Retrofit, DTO, intercepteurs, API v1
│   ├── security/                     # Keystore, Tink, enveloppe d'empreinte, vérification ECDSA
│   ├── notifications/                # SORTANT : canaux, AlertNotifier, actions, deep links (§5.2)
│   └── testing/                      # Faux repositories, règles de test, données d'exemple
│
├── engine/                           # Moteur d'analyse local, sans Android UI (§6)
│   ├── api/                          # Contrat : ThreatAnalyzer, AnalysisInput, Detector, ThreatAssessment
│   ├── preprocessing/                # Normalisation, extraction d'URL, features (port de FeatureExtraction.kt)
│   ├── rules/                        # Moteur de règles (règles signées téléchargées)
│   ├── inference/                    # LiteRT + fastText (port de LocalThreatModel/LocalTextClassifier)
│   ├── url/                          # LinkGuard : normalisation, sosies de domaine, raccourcisseurs
│   ├── scoring/                      # Fusion des signaux, calibration, niveau, confiance
│   └── explain/                      # Raisons et recommandations lisibles (FR/EN)
│
├── monitoring/                       # ENTRANT : écoute des notifications (§5.1)
│   ├── listener/                     # SafeDmNotificationListenerService
│   ├── filter/                       # Filtres : résumé de groupe, contenu masqué, doublons…
│   ├── source/                       # SourceAdapter par application (WhatsApp, SMS, Telegram, Gmail…)
│   └── health/                       # ProtectionHealthMonitor (accès, batterie, permissions)
│
├── update/                           # Mises à jour signées : modèles, règles, rollback
│   ├── manifest/  ├── verification/  └── install/
│
├── feature/                          # Un module par domaine fonctionnel, chacun dans le même format
│   ├── onboarding/                   # Splash, Bienvenue, Applications à protéger, Batterie
│   ├── home/                         # Accueil
│   ├── verify/                       # Feuille Vérifier, Vérification en cours, Erreur, QR
│   ├── result/                       # Résultat (Critique, Sûr, Incertain), partagé par Alertes et Vérifier
│   ├── linkguard/                    # Lien bloqué (+ interception des liens partagés)
│   ├── alerts/                       # Liste, filtres, regroupement, état vide
│   ├── report/                       # Signaler, Connexion facultative, Signalement envoyé
│   ├── guide/                        # Guide, Leçon, Défi « Arnaque ou pas ? », série de jours
│   ├── community/                    # Tendances agrégées
│   └── settings/                     # Réglages, État de la protection
│
└── workers/                          # Workers WorkManager : modèles, règles, synchronisation, digest
```

### 2.1 Format standard d'un module `feature/*`

```
feature/alerts/
├── navigation/AlertsNavigation.kt    # Routes @Serializable + NavGraphBuilder.alertsGraph()
├── AlertsScreen.kt                   # Composable « stateless » : (state, onAction) -> UI
├── AlertsRoute.kt                    # Relie ViewModel et écran (collectAsStateWithLifecycle)
├── AlertsViewModel.kt                # Expose StateFlow<AlertsUiState>, reçoit des AlertsAction
├── AlertsUiState.kt                  # sealed interface : Loading | Empty | Content | Error
├── AlertsAction.kt                   # Intentions utilisateur (FilterChanged, AlertClicked…)
└── component/                        # Composants propres à cette feature (rares)
```

**Règles.**
- **L'écran ne connaît pas le ViewModel**, ce qui permet de faire des previews et des tests de captures sans Hilt.
- **Tous les états de la maquette existent** dans `UiState` : vide, erreur, chargement, contenu.
- **Effets ponctuels** (snackbar, navigation) : un `Channel` exposé en `Flow`, jamais stocké dans l'état.

### 2.2 Règles de dépendance (vérifiées par un test d'architecture)

```
app ──> feature/* ──> core:ui ──> core:designsystem
            │            └──────> core:model
            └──> core:domain ──> core:model
core:data ──> core:database, core:datastore, core:network, core:security, engine:api
monitoring ──> engine:api, core:domain, core:notifications
engine:* ──> engine:api, core:model        (jamais core:network)
```

- **Une feature ne dépend jamais d'une autre feature.** Elles communiquent par la navigation (routes de `core:model` ou des modules `navigation`).
- **`engine` n'a pas accès au réseau.** C'est la vie privée garantie par la structure.
- **`core:designsystem` ne dépend de rien du domaine.**

## 3. Design system dans le code (tokens)

### 3.1 Trois niveaux de tokens

1. **Palette brute** (`token/Palette.kt`, `internal`, jamais utilisée par les features) : `Ink = Color(0xFF0B2545)`, `Blue600`, `BlueSignal`, `Sky`, `Mist`, `Rule`, `Body`, `Sub`, `Red700 (#B42318)`, `RedField (#FEF3F2)`, `RedInk (#7A271A)`, `Green700 (#027A48)`, `GreenField (#ECFDF3)`, `GreenInk (#05603A)`, `Amber…`
2. **Tokens sémantiques** (`SafeDmColors`, data class immuable, exposée par `LocalSafeDmColors`). Ce sont des rôles, pas des couleurs :
   - `background`, `surface`, `surfaceMist`, `fieldHero` (ciel), `rule`
   - `textPrimary` (encre), `textBody`, `textSecondary`
   - `actionPrimary` / `onActionPrimary`, `actionInk` / `onActionInk`, `actionTonal`
   - `severity: SeverityColors` avec `safe`, `uncertain`, `medium`, `high`, `critical`. Chacune a `badge`, `onBadge`, `field`, `onField`, `icon`.
3. **Thème M3** : `lightColorScheme(primary = actionPrimary, background = background, surface = surface, surfaceContainer = surfaceMist, outline = rule, error = severity.critical.badge, …)`. Les composants M3 standards (Switch, Checkbox, TextField) héritent donc de la marque automatiquement.

```kotlin
// Usage dans un écran : uniquement des rôles
Text("Dernières alertes", style = SafeDmTheme.type.section, color = SafeDmTheme.colors.textPrimary)
RiskBadge(severity = alert.severity)   // les couleurs viennent de SafeDmTheme.colors.severity
```

Ajouter un thème sombre plus tard reviendra à écrire un second `SafeDmColors`, sans changer un seul écran.

### 3.2 Typographie

- **Polices embarquées** : Archivo (variable, largeur 87,5 %, graisse 800) et Inter, dans `core/designsystem/src/main/res/font/`.
- **`SafeDmTypography`** avec les rôles `displayLarge (44/44)`, `display (40/40)`, `headline (32/34)`, `section (17/600)`, `bodyLarge (16/24)`, `body (15/22)`, `label (16/600)`, `caption (13)`. Correspondance M3 : voir `DESIGN.md`, section Plateforme.
- **Tout est en `sp`**, testé à 130 % de taille de police.

### 3.3 Formes, espacements, mouvement

- **Formes :** `ShapeTokens` : `pill`, `card = 28.dp`, `panel = 32.dp`, `field = 24.dp`, `sheet = 32.dp (haut)`.
- **Espacements :** `SpacingTokens` : `xs 4, sm 8, md 12, lg 16, xl 20, xxl 24, xxxl 32`, avec des marges d'écran de `20.dp`.
- **Ombre :** une seule, `ElevationTokens.floating`, pour la boîte Vérifier et les feuilles.
- **Mouvement :** `MotionTokens`, avec des durées de 150, 200 et 250 ms et l'easing standard M3. Le réglage système « Supprimer les animations » est respecté.

### 3.4 Composants réutilisables (tirés des 24 écrans)

| Composant | Variantes / paramètres | Écrans |
|---|---|---|
| `SafeDmButton` | `Primary`, `Ink`, `Outline`, `Tonal`, `Text` ; `leadingIcon`, `loading`, `enabled` | Tous |
| `Capsule` | icône, texte, ton (`neutral`, `safe`, `warning`), fond (`white` ou `mist`) | Accueil, Bienvenue, Signalement envoyé |
| `IconDisc` | taille 32, 40, 48, 64 ou 80 ; ton | Raisons, Réglages, états vides |
| `RiskBadge` | `Severity` → libellé + couleurs, toujours avec texte | Alertes, Résultats, Notification |
| `RuleRow` / `RuleList` | disque, titre, texte, élément de fin ; filet au-dessus | Raisons, Réglages, Leçon, État |
| `HeroField` | ton `sky`, `danger` ou `safe` ; slot de contenu | Accueil, Résultats, Lien bloqué, Guide |
| `DisplayTitle` | Archivo, nombre de lignes, couleur selon le champ | Tous les titres |
| `SafeDmTopBar` | navigation (retour ou fermer), titre, actions | Écrans enfants |
| `SafeDmNavigationBar` | 4 destinations, indicateur ciel | Onglets |
| `BottomActionBar` | 1 ou 2 actions, gestion des insets | Résultats, Signaler, Onboarding |
| `FilterChipRow` | puces avec compteur | Alertes |
| `SettingRow` | `chevron`, `switch` ou `danger` | Réglages |
| `SourceAvatar` | initiale ou icône d'app (Coil) | Alertes, Sources |
| `MessageQuote` / `ChatBubble` | surlignage des passages suspects | Résultat, Défi, Leçon |
| `UrlPill` | URL monospace coupée aux bons endroits, gravité | Résultat, Lien bloqué |
| `StepProgress` | étapes `done`, `running` ou `todo` | Vérification en cours |
| `StatusScreen` | gabarit état vide, erreur ou succès : disque, titre, texte, actions | Erreur, Alertes vides, Signalement envoyé |
| `ProgressHeader` | « Étape n sur 3 » + barre | Onboarding |
| `ChoiceButton` | `idle`, `correct` ou `wrong` | Défi |

**Réalisé (étape 2) :** les 19 composants, plus `MistCard`, `Rule` et `SafeDmLogo`, sont dans `core:designsystem`. `SeverityBadge`, `AlertRow` et `VerdictHeader` sont dans `core:ui`. Les fonctions `rangesOf()` et `breakableUrl()` sont testées.

**Chaque composant** a une `@Preview` par variante et un test de capture Roborazzi. Un changement visuel non voulu fait donc échouer la CI.

## 4. Flux de données d'un écran (exemple : Alertes)

```
AlertDao (Flow<List<AlertEntity>>)
  → AlertRepository.observeAlerts(filter)                 // core:data, mappe l'entité vers le modèle
  → ObserveGroupedAlertsUseCase                           // core:domain : regroupe par jour et rafales similaires
  → AlertsViewModel (stateIn → StateFlow<AlertsUiState>)
  → AlertsRoute → AlertsScreen(state, onAction)
```

L'écran est rafraîchi automatiquement à chaque nouvelle alerte écrite en base par le listener. Il n'y a ni bus d'événements ni rafraîchissement manuel.

## 5. Notifications : la partie critique

### 5.1 Entrant : de la notification reçue à l'alerte

```
SafeDmNotificationListenerService.onNotificationPosted(sbn)
  │
  ├─ NotificationFilterChain           (monitoring/filter, chaque filtre est une classe testée)
  │    ├─ IgnoreOwnPackageFilter
  │    ├─ IgnoreOngoingFilter
  │    ├─ IgnoreGroupSummaryFilter       ← corrige les rafales « 5593 messages from 79 chats »
  │    ├─ IgnoreRedactedContentFilter    ← corrige « Contenu sensible masqué » (Android 15)
  │    ├─ MonitoredSourceFilter          (sources choisies dans DataStore)
  │    └─ DuplicateFilter                (clé + empreinte, fenêtre de quelques secondes)
  │
  ├─ SourceAdapter (choisi par nom de package, via multibinding)
  │    WhatsAppAdapter, SmsAdapter, TelegramAdapter, GmailAdapter…
  │    → extrait expéditeur, texte (MessagingStyle), conversation → NotificationMessage
  │
  ├─ AnalysisQueue (Channel borné, CoroutineScope du service, SupervisorJob)
  │    → ThreatAnalyzer.analyze(AnalysisInput)   (engine, < 500 ms visé)
  │
  ├─ AlertRepository.save(assessment)  (Room chiffré ; seulement si gravité ≥ seuil réglable)
  │
  └─ AlertNotifier.notify(alert)       (core:notifications, §5.2)
```

- **Ajouter une application surveillée** = une classe `SourceAdapter` + `@IntoMap @StringKey("org.telegram.messenger")`. Rien d'autre ne change.
- **Ajouter un filtre** = une classe `NotificationFilter` + `@IntoSet`, avec un ordre déclaré.
- **Le service ne fait qu'orchestrer.** Toute la logique vit dans des classes injectées et testables sans appareil.

### 5.2 Sortant : les notifications que SafeDM affiche

**Les canaux sont déclarés à un seul endroit** (`core/notifications/SafeDmChannel.kt`) :

| Canal | Importance | Usage |
|---|---|---|
| `alerts_critical` | HIGH (heads-up, vibration) | Verdict Critique : l'alerte active recommandée par la recherche |
| `alerts_warning` | DEFAULT | Élevé, Moyen |
| `alerts_quiet` | LOW | Incertain (sans son) |
| `protection_status` | LOW | Accès retiré, optimisation batterie active, modèle à mettre à jour |
| `weekly_digest` | LOW | Bilan hebdomadaire |
| `dns_protection` | LOW | Service de premier plan DNS (existant) |

`AlertNotifier` applique les règles suivantes :
- **Contenu :** ce qu'il faut faire, puis pourquoi, jamais le texte complet. Si « Masquer le texte des alertes » est activé, le message n'apparaît pas du tout.
- **Écran verrouillé :** `VISIBILITY_PRIVATE` avec une `publicVersion` (« SafeDM a bloqué une arnaque probable »).
- **Actions :**
  - « Voir pourquoi » ouvre un deep link vers la route `Result(alertId)` grâce à `navDeepLink`.
  - « Ce n'est pas une arnaque » passe par un `BroadcastReceiver`, qui appelle `SubmitFeedbackUseCase` sans ouvrir l'app.
- **Regroupement :** par source (`setGroup`). Si plusieurs alertes arrivent en rafale, on affiche un seul résumé.
- **Permission Android 13+ :** `POST_NOTIFICATIONS` est demandée dans l'onboarding. Un refus est visible dans État de la protection.

Ajouter un type de notification revient à ajouter une entrée dans `SafeDmChannel` et une méthode dans `AlertNotifier` (ou un `NotificationSpec` dédié).

### 5.3 Fiabilité (l'écoute ne doit pas s'arrêter)

- **`ProtectionHealthMonitor`** expose un `Flow<ProtectionHealth>` : accès aux notifications, optimisation batterie, `POST_NOTIFICATIONS`, état du modèle, dernière analyse. Ce flux alimente l'Accueil, État de la protection et le canal `protection_status`.
- **Relance de l'écoute :** `requestRebind()` est appelé si le listener est déconnecté (`onListenerDisconnected`), plus une vérification au démarrage de l'app et après un redémarrage du téléphone.
- **Fabricants agressifs :** une table dans `monitoring/health/OemBatteryGuide.kt` (Tecno, Infinix, itel, Samsung, Xiaomi…) donne le chemin vers le bon réglage pour l'écran Batterie.

## 6. Moteur d'analyse extensible (`engine`)

```kotlin
interface Detector {                       // engine:api
    val id: String
    suspend fun detect(input: PreprocessedInput): List<Signal>
}

class ThreatAnalyzer @Inject constructor(
    private val preprocessor: Preprocessor,
    private val detectors: Set<@JvmSuppressWildcards Detector>,   // multibinding
    private val scorer: RiskScorer,
    private val explainer: Explainer,
) { suspend fun analyze(input: AnalysisInput): ThreatAssessment }
```

- **Détecteurs initiaux :**
  - `RulesDetector` : règles signées de `/rules/latest`.
  - `TextModelDetector` : fastText ou LiteRT.
  - `UrlDetector` : LinkGuard, avec sosies de domaine et raccourcisseurs.
  - `ContextDetector` : urgence, argent, code, expéditeur.
- **`ThreatAssessment`** reprend le contrat du cahier V2 : `category`, `riskScore 0–100`, `severity`, `confidence`, `signals`, `reasons`, `recommendations`, `modelVersion`.
- **Gravité et confiance sont séparées.** Une confiance basse donne toujours `Severity.UNCERTAIN`, jamais « Moyen ».
- **Ajouter un détecteur** (usurpation, ingénierie sociale…) = une classe + `@IntoSet`. Le scoring pondère les signaux selon des poids fournis par les règles et le modèle signés.
- **Code repris** depuis `safedm-mobile/plugins/safedm-nls/android/` : `FeatureExtraction.kt`, `LocalThreatModel.kt`, `LocalTextClassifier.kt`, `FastTextRuntime.kt`, `SimilarityHash.kt`. Les tests de parité (`FeatureParityCheck.kt`, `LocalThreatModelCheck.kt`) deviennent des tests JUnit.

## 7. Sécurité et données

- **Historique :** Room + SQLCipher. La clé est générée aléatoirement puis chiffrée par une clé Keystore. Rétention de 7 jours par un worker, et effacement total possible depuis Réglages.
- **Signalements : uniquement par empreinte** (décision produit). `CreateFingerprintReportUseCase` produit `similarity_hash`, `source`, `severity`, `observed_at` et `application_package`, chiffrés dans une enveloppe (RSA-OAEP SHA-256 + AES-256-GCM, même format que `fingerprintEnvelope.js`) puis envoyés à `/reports/fingerprint/envelope`. **L'API `POST /reports` avec `content` n'est pas portée.**
- **Mises à jour de modèles et de règles :** manifeste signé ECDSA P-256, vérifié avec la clé publique embarquée. On contrôle ensuite le SHA-256, refuse les versions plus anciennes, installe dans une zone temporaire et n'active qu'après un auto-test, avec retour possible au modèle précédent. La rotation de clé est prévue par une liste de clés de confiance versionnée.
- **Réseau :** HTTPS uniquement (`network_security_config`). Le jeton d'authentification est chiffré par une clé AES-GCM du Keystore. Les DTO restent séparés des modèles du domaine.

## 8. Qualité et garde-fous automatiques

- **Lint maison :**
  - `NoRawColor` : `Color(0x…)` est interdit hors de `core:designsystem`.
  - `NoHardcodedDp` : `dp` en dur interdit dans `feature/*`, sauf les tokens.
  - `NoMaterialButtonInFeature` : il faut utiliser `SafeDmButton`.
- **Test d'architecture** (Konsist) : il vérifie les règles du §2.2.
- **CI :** build, tests unitaires, captures Roborazzi, detekt et lint à chaque PR (`docs/MOBILE_CI.md` sera mis à jour).
- **Accessibilité :**
  - `contentDescription` obligatoire sur les icônes seules ;
  - tests Compose avec police à 130 % ;
  - cibles de 48 dp minimum, vérifiées par `Modifier.minimumInteractiveComponentSize()`.

## 9. Étapes

| # | Étape | Contenu | Validation |
|---|---|---|---|
| 1 | **Fondations** | `safedm-android/`, build-logic, catalogue de versions, modules vides, CI, lint maison | Build vert, test d'architecture vert |
| 2 | **Design system** | Tokens, polices, thème, les 19 composants du §3.4 avec previews et captures | Planche de composants identique au canevas |
| 3 | **Coquille de l'app** | `MainActivity` edge-to-edge, splash API 31+, NavHost, barre à 4 onglets, retour prédictif, deep links | Navigation entre les 24 écrans (données factices) |
| 4 | **Données et sécurité** | Room + SQLCipher, DataStore, réseau, auth, enveloppe d'empreinte, migration des préférences RN | Tests unitaires et d'intégration |
| 5 | **Moteur** | Portage des fichiers Kotlin natifs, `ThreatAnalyzer`, détecteurs, scoring, explications | Tests de parité avec l'app RN sur un jeu de messages |
| 6 | **Notifications** | Listener, filtres, adaptateurs, file d'analyse, `AlertNotifier`, canaux, actions, suivi de l'état de la protection | Tests sur appareil : WhatsApp, SMS, Telegram ; rafale ; contenu masqué |
| 7 | **Features, parcours 2 et 3** | Accueil, Vérifier, Résultats, Lien bloqué, QR, Alertes, Signaler, Connexion | Scénarios du MVP (cahier V2, §10.1) |
| 8 | **Features, parcours 1 et 4** | Onboarding, Guide, Leçon, Défi et série, Réglages, État, Communauté | Parcours complet du premier lancement |
| 9 | **Mises à jour signées** | Workers de modèles et de règles, rollback, anti-retour en arrière | Mise à jour invalide refusée, valide activée |
| 10 | **Durcissement et sortie** | TalkBack, police 130 %, tablette (rail de navigation), performance (< 500 ms médiane), batterie, test interne puis 5 % puis 100 % | Checklist qualité, puis remplacement de l'app RN |

**Réalisé (étape 3) :** les 10 features ont leurs écrans branchés dans `app/navigation/SafeDmNavHost.kt`, le seul endroit qui relie les features entre elles. La barre à 4 onglets (`TopLevelDestination`) garde la pile de chaque onglet. Le démarrage passe par l'API SplashScreen, qui reste affichée jusqu'à ce que l'on sache si l'onboarding est fait. L'app ouvre les liens `safedm://alert/{id}` (à froid et via `onNewIntent`) et gère le retour prédictif. L'app a été testée sur l'émulateur (API 35) et sur un vrai téléphone (Moto g stylus 5G, Android 15) ; la release R8 compile (2,6 Mo).
Les données restent factices derrière les interfaces du domaine : alertes, analyse, préférences (en mémoire, réinitialisées au redémarrage), connexion, envoi des signalements, tendances de la communauté, état de la protection, série du Guide, verdict du lien (construit à partir du vrai lien). Les leçons 2 à 4, la caméra QR, l'analyse de fichiers et les documents légaux viennent aux étapes 4 à 8.

**Réalisé (étape 4) :**
- **Historique :** Room + SQLCipher (`core:database`). La phrase de passe aléatoire est chiffrée par une clé Keystore (`SecretStore`). Si elle est illisible (sauvegarde restaurée ailleurs), la base est recréée vide. La rétention de 7 jours s'applique à chaque lecture et écriture. La vérification manuelle enregistre son verdict dans cette base.
- **Préférences :** DataStore (`core:datastore`), avec une migration unique des préférences de l'app RN : `RKStorage` / `catalystLocalStorage` (onboarding, consentements, apps surveillées). L'historique RN n'est pas repris, et le jeton RN (expo-secure-store) non plus : il faut se reconnecter.
- **Réseau :** Retrofit + OkHttp + kotlinx-serialization (`core:network`). Les DTO sont séparés du domaine. L'URL et les clés publiques viennent de `local.properties`, des propriétés Gradle ou de l'environnement (`safedm.apiBaseUrl`, `safedm.fingerprintPublicKey`, `safedm.firebaseApiKey`). `network_security_config` impose HTTPS ; le HTTP n'est accepté qu'en debug, vers 10.0.2.2 et localhost.
- **Compte :** `/auth/login` et `/auth/register` (identifiant). L'e-mail passe par Firebase via l'API REST Identity Toolkit, puis `/auth/firebase`, seulement si `safedm.firebaseApiKey` est configurée. Le jeton est chiffré par le Keystore. Un 401 sur un signalement déconnecte proprement.
- **Signalements :** empreinte seule (SimHash, identique à RN). Elle est mise sous enveloppe et envoyée à `/reports/fingerprint/envelope` si `safedm.fingerprintPublicKey` est définie, sinon envoyée en clair à `/reports/fingerprint` (aucun contenu dans les deux cas). L'annulation passe par `DELETE /reports/{id}`. On peut aussi signaler un message collé, sans alerte.
- **Documents légaux :** servis par `/legal/documents` et ouverts depuis Bienvenue et Réglages.
- **Écarts au plan :**
  - Le chiffrement des secrets utilise directement AES-GCM du Keystore au lieu de Tink : une dépendance en moins pour deux secrets.
  - DataStore Preferences remplace Proto : six clés simples ne justifient pas un schéma.
- **Vérifié :** les tests passent (enveloppe, SimHash, migration RN, contrat JSON de l'API) et la release R8 compile. Sur le téléphone :
  - conditions chargées depuis la production ;
  - préférences et historique conservés après arrêt forcé et réinstallation ;
  - erreur 401 de connexion affichée.
- **Pas encore vérifié :**
  - Un envoi réel de signalement, qui demande un compte de test sur le serveur.
  - La compatibilité de l'enveloppe avec le déchiffrement Python, car la clé serveur n'est pas configurée.
- **Restent factices :**
  - le moteur d'analyse (étape 5) ;
  - les tendances de la communauté : `/threats/community` ne renvoie pas de catégorie, donc pas de tendances calculables.

**Réalisé (après l'étape 4, retours sur le téléphone) :**
- **Onboarding en 5 écrans :** Bienvenue → Comment ça marche (exemple d'alerte) → Applications → Autorisations → Batterie. L'écran Autorisations demande l'accès aux notifications et la permission `POST_NOTIFICATIONS` (Android 13+), qui manquait. Sans elle, les alertes de SafeDM restaient muettes. L'Accueil et l'État de la protection tiennent compte des deux.
- **Applications :** les « Recommandées » (messageries, cochées par défaut), puis « Autres applications ». Celles-ci reprennent toutes les apps du lanceur (`<queries>` sur l'intent LAUNCHER, sans `QUERY_ALL_PACKAGES`), avec une recherche, en protection de base. Nouvelle source `MessageSource.OTHER` ; l'alerte garde le paquet et le nom de l'app (Room v2, migration 1→2).
- **Transitions :** la barre d'onglets est posée par-dessus le contenu et glisse avec la transition. Avant, elle disparaissait d'un coup et redimensionnait les écrans en pleine animation.
- **APK direct :** les releases ne gardent que les processeurs ARM ; l'APK passe de 31,6 à 16,4 Mo.

**Réalisé (étape 5, moteur) :**
- **Briques :** `engine:api` (contrats, `ThreatAnalyzer`) ; `preprocessing` (texte replié avec positions d'origine, camouflage, liens avec ou sans schéma, et les 50 caractéristiques V3) ; `rules` (`ContextDetector`) ; `url` (`UrlDetector`) ; `scoring` (`WeightedRiskScorer`) ; `explain` (`FrenchExplainer`). Elles sont assemblées dans `core:data` (`EngineModule`).
- **Détecteurs :**
  - code secret demandé (formes impératives seulement) ;
  - code USSD de transfert (un code de menu comme `*909#` ne compte pas) ;
  - argent, frais d'avance, menace de blocage, identifiants ;
  - faux gain, emploi, investissement ;
  - « j'ai changé de numéro », proche en urgence, faux service officiel, urgence ;
  - liens : raccourcis, IP, punycode, extensions à risque, `.apk`, marques ouest-africaines imitées (Flooz, T-Money, MTN, Orange, Wave, banques…).
- **Contre-indice :** un code reçu avec la consigne « ne le partagez pas » est un vrai SMS de banque ou de service. Il fait baisser le risque.
- **Confiance séparée de la gravité :** un seul indice moyen donne « Incertain ». Les « Autres applications » demandent plus d'indices (−10), pour limiter les fausses alertes.
- **Écrans :** la vérification manuelle et l'écran « Lien bloqué » utilisent le moteur. Le verdict provisoire et les exemples factices sont supprimés. Un lien sans piège est présenté comme tel.
- **Tests :**
  - parité bit à bit avec Python sur les 21 vecteurs dorés du backend ;
  - un corpus de 19 messages : arnaques typiques et messages légitimes (reçu Flooz, code WhatsApp, OTP bancaire, promotion opérateur, conversation, lien officiel).
- **Modèle entraîné :** le patch du backend est encore en statut `research`, avec des poids incohérents (demander un code y *baisse* le risque). Il n'est pas branché. L'extraction des 50 caractéristiques est prête pour un futur `ModelDetector`.

**Réalisé (liens et informations pratiques) :**
- **Vérification des liens à l'ouverture :**
  - SafeDM peut devenir l'application qui ouvre les liens (rôle « navigateur » d'Android, demandé depuis Réglages → « Vérifier les liens avant ouverture »). Le réglage reflète l'état réel.
  - `LinkCheckActivity` est transparente et hors des récents. Un lien sans piège part directement dans le navigateur, sans écran. Un lien suspect affiche « Lien bloqué » ; le retour ramène dans l'app d'origine.
  - `ExternalBrowser` n'envoie jamais un lien vers SafeDM lui-même. S'il y a plusieurs navigateurs, Android demande lequel une fois, et le choix est retenu.
- **Partager vers SafeDM** (`ACTION_SEND`) et **texte sélectionné → « Vérifier avec SafeDM »** (`PROCESS_TEXT`) : un lien seul ouvre l'écran du lien, un message est vérifié aussitôt.
- **Informations pratiques :**
  - `MessageFacts` (`engine:preprocessing`) extrait les montants, numéros, codes USSD, opérateurs, liens et délais, cités tels qu'écrits.
  - Le résultat les affiche dans « Ce que contient le message ». Elles sont conservées dans Room (v3, migration 2→3).
  - Elles ne changent pas le verdict.

**Réalisé (mises à jour signées et Défi) :**
- **Backend :**
  - `app/services/intel_bundle.py` signe chaque paquet octet par octet (ECDSA P-256 / SHA-256) et refuse un contenu dangereux : domaine majeur bloqué, règle trop large ou motif illisible, quiz incohérent.
  - Points publics sans compte : `GET /intel/latest` (index) et `GET /intel/bundles/{v}` (fichier immuable).
  - `scripts/publish_intel_bundle.py` génère la clé (`--new-key`, hors du dépôt), puis publie la version suivante. Les versions ne reculent jamais.
  - Contenu de départ : `artifacts/intel/source.json`.
- **App (`update`) :**
  - Contrôles avant installation : taille, SHA-256, signature, version (> déjà vue, égale au manifeste), version minimale de l'app, plus les mêmes contrôles de contenu que le serveur.
  - Bascule atomique, conservation du paquet précédent et retour automatique si l'actif est abîmé.
  - `DetectionUpdateWorker` vérifie deux fois par jour, avec réseau.
  - Sans `safedm.intelPublicKey` dans le build, rien n'est installé.
  - Tests : signatures produites par le code Python, octet modifié, autre clé, retour en arrière, manifeste menteur.
- **Moteur :**
  - les domaines bloqués donnent `KNOWN_BAD_LINK` ;
  - les marques et domaines officiels s'ajoutent aux marques embarquées ;
  - des règles de phrases sont ajoutées, avec un poids de 1 à 40.
- **Défi :**
  - 5 questions par jour (stables dans la journée), dont 2 sur les pièges réellement reçus cette semaine ;
  - questions embarquées complétées par celles du paquet ;
  - choix multiples plus « Je ne sais pas ».
- **Progression :** la série et les leçons lues sont persistées (DataStore). Elles remplacent les valeurs d'exemple.
- **Leçons :** les leçons « concours », « changement de numéro » et « faux lien » sont rédigées. « J'ai été arnaqué·e » a sa propre page ; avant, elle ouvrait la leçon Mobile Money.
- **Résultat :** une alerte propose la leçon du piège correspondant.
- **Réglages :** la vraie version de l'app et le numéro des règles de détection actives remplacent les constantes.

**Réalisé (canal Actualités) :**
- **Backend :**
  - table `bulletins` (migration `0011`) ;
  - flux public `GET /bulletins`, sans compte ni identifiant, 50 au plus, seulement les bulletins publiés et non expirés ;
  - admin `/admin/bulletins` (brouillon, publier, retirer ; un bulletin publié ne se supprime pas, il se retire) ;
  - `scripts/draft_bulletins.py` propose des brouillons à partir de CISA KEV, en ne gardant que ce qui touche un téléphone (Android, Chrome, WhatsApp, Samsung, Qualcomm…). Rien n'est publié sans relecture.
- **Dashboard :** page « Actualités » pour rédiger, relire, publier et retirer.
- **App :**
  - module `feature:news` (liste, détail, lien profond `safedm://news/{id}`) ;
  - Room v4 garde les actualités hors ligne ; le serveur fait foi (un bulletin retiré disparaît, l'état « lu » est conservé) ;
  - `NewsSyncWorker` synchronise toutes les 6 h, sans Firebase ;
  - deux canaux de notification, « Actualités » et « Actualités urgentes ». Les bulletins « à savoir » ne notifient jamais. Au plus 3 notifications par synchronisation, seulement pour les bulletins de moins de 48 h ;
  - interrupteur dans Réglages ; section sur l'Accueil quand il y a une actualité.

**Réalisé (étape 6, écoute des notifications) :**
- **`SafeDmNotificationListener`** lit chaque notification (dernier message MessagingStyle, sinon texte long ou court) et la place dans une file bornée. Seule la lecture se fait sur le fil du système.
- **Sources :** seules les applications cochées sont lues : WhatsApp, Telegram, Gmail, SMS (application SMS par défaut et applications SMS connues, dont Tecno, Infinix et itel), plus les autres applications choisies.
- **Messages ignorés :** ceux de SafeDM, les notifications en cours, les résumés de groupe (« 5593 messages from 79 chats »), les appels, les contenus masqués par Android 15, les réponses envoyées par la personne, les messages trop courts, et les doublons republiés pendant 10 min.
- **Analyse :** locale, par `IncomingMessageAnalyzer`.
  - Message sûr : rien n'est gardé, seul le compteur avance.
  - Sinon : alerte dans l'historique chiffré.
- **Notification `AlertNotifier` :**
  - « Arnaques probables » (critique, prioritaire) et « Messages suspects » (moyen et élevé). Incertain : historique seulement.
  - Jamais le texte du message ; version publique sur l'écran verrouillé.
  - Lien profond vers le détail.
- **Indicateur sur l'Accueil :** « N messages vérifiés aujourd'hui », sinon l'heure du dernier, sinon « En attente d'un premier message ». C'est un compteur, sans texte ni expéditeur.
- **Reconnexion :** `requestRebind` si Android coupe l'écoute.
- **Tirer pour actualiser** sur l'Accueil (accès et actualités) et sur Actualités.

**Réalisé (fin de l'étape 6) :**
- Actions de l'alerte : « Voir pourquoi » et « Pas une arnaque ». Cette dernière retire l'alerte sans ouvrir l'app.
- Résumé « N messages suspects » dès 2 alertes affichées.
- Canal « État de la protection » : prévient une fois si l'accès aux notifications est retiré (vérification toutes les 6 h) ; l'avertissement disparaît quand l'écoute revient.
- Après un redémarrage ou une mise à jour de SafeDM, l'écoute est demandée de nouveau et l'état est vérifié.

**Réalisé (stabilisation) :**
- **Communauté :** les vraies tendances remplacent les chiffres d'exemple.
  - Le serveur garde la catégorie des signalements (migration `0012`) et publie `GET /threats/trends`, public : des totaux par famille sur 7 jours, comparés à la semaine d'avant.
  - Une famille n'apparaît qu'à partir de 5 signalements.
  - L'app gère les états vide et hors ligne, et le geste tirer pour actualiser.
- **Fichiers :** le bouton « Analyser un fichier » est masqué tant que l'analyse n'existe pas.
- **Accueil, carte du Défi :** affiche l'état réel (fait aujourd'hui, série) et un texte exact.
- **Session :** au démarrage, le jeton chiffré fait foi pour le nom de compte.
- **Textes :** les derniers libellés en dur sont dans les ressources (accessibilité).
- **Tests :**
  - lecture des notifications avec Robolectric (WhatsApp, groupe, SMS, réponse, résumé) ;
  - filtres ;
  - tendances (backend).

**Réalisé (étape 10, en cours) :**
- **Performance :** test garde-fou sur la JVM (médiane 0,3 ms, p95 6 ms ; échec au-delà de 20 / 100 ms). Reste à mesurer sur un téléphone d'entrée de gamme.
- **Accessibilité :** captures des écrans Accueil, Résultat, Actualités et Communauté à 130 % de police.
  - Elles ont révélé des libellés de bouton coupés (« Pas une » au lieu de « Pas une arnaque »).
  - Correction : les boutons passent sur 2 lignes au lieu de couper.
- **Grand écran (≥ 600 dp) :** rail de navigation latéral et contenu centré, d'au plus 720 dp de large.
- **Restent :**
  - passage TalkBack sur un téléphone ;
  - mesure de la batterie sur 24 h (`adb shell dumpsys batterystats`) ;
  - diffusion : test interne, puis 5 %, puis 100 % ;
  - remplacement de l'app RN : même `applicationId` et clé de signature, migration des préférences déjà prête.

**Feuille de route décidée (2026-12-05) :**
1. **Mises à jour signées (« SafeDM Intelligence Updates », étape 9 élargie).** Un seul paquet signé (ECDSA P-256, clé publique embarquée, clé privée hors du dépôt) contient :
   - listes de domaines malveillants (URLhaus, PhishTank et signalements vérifiés) ;
   - marques et domaines officiels ;
   - mots-clés et poids des règles ;
   - leçons et quiz.
   Côté app : SHA-256, version strictement croissante, installation en zone temporaire, auto-test sur le corpus, puis activation, avec retour possible au paquet précédent. Le manifeste actuel du backend (`/rules/latest`) n'est pas réellement signé (`public_key_hex: "demo"`, clé dans le manifeste) et exige une connexion : il est à remplacer par un point public.
2. **Canal d'actualités sécurité :**
   - Bulletins rédigés et validés dans le dashboard. Les sources (CISA KEV pour Android, WhatsApp et navigateurs ; campagnes signalées) proposent des brouillons ; un humain publie.
   - L'app les récupère par un worker (une à deux fois par jour, sans Firebase, ce qui marche aussi pour l'APK direct). Elle les notifie sur un canal « Actualités » désactivable et les garde hors ligne.
3. **Quiz repensé :**
   - questions tirées des vraies arnaques du moment (mises à jour par le paquet signé) ;
   - après une alerte, la leçon correspondant à la catégorie est proposée ;
   - le Défi garde la série.
4. **TogoLM :** à évaluer (sources, conditions d'utilisation, disponibilité) avant tout usage. Jamais appelé depuis l'app ; seulement côté serveur, pour aider à rédiger du contenu relu.

Les étapes 1 à 3 donnent déjà une app navigable fidèle au canevas. Les étapes 4 à 6 sont le cœur technique ; les étapes 7 et 8 vont vite une fois ces bases posées.

## 10. Recette : ajouter une nouvelle fonctionnalité plus tard

| Je veux… | Je fais… |
|---|---|
| Un nouvel écran ou domaine | `feature/xxx` avec le plugin `safedm.android.feature`, le format standard du §2.1, puis `xxxGraph()` branché dans `app` |
| Surveiller une nouvelle app | Un `SourceAdapter` + une entrée de multibinding + une ligne dans l'écran Sources |
| Un nouveau type de menace | Un `Detector` + une valeur `ThreatCategory` + les textes dans `explain` |
| Un nouveau type de notification | Une entrée `SafeDmChannel` + une méthode `AlertNotifier` |
| Un nouveau composant visuel | Dans `core:designsystem/component`, avec preview et capture. Uniquement des tokens |
| Une nouvelle couleur | Un rôle sémantique dans `SafeDmColors`, jamais un hex dans un écran |
| Une tâche en arrière-plan | Un worker dans `workers/`, planifié depuis `app` |

## 11. Décisions prises (2026-12-04)

1. **Dossier :** `safedm-android/` à la racine du dépôt, à côté de `safedm-mobile/`.
2. **Données de l'app RN :** on migre les préférences et on repart avec un historique vide.
3. **Authentification :** on garde les deux voies (`/auth/firebase` et `/auth/login`) pour l'instant.
4. **Distribution :** Play Store **et** APK direct. Il y a deux saveurs Gradle :
   - `play` : mises à jour via Google Play ;
   - `direct` : APK signé, avec une vérification de mise à jour dans l'app.

   Le code métier est le même ; seule la couche « distribution » change.
