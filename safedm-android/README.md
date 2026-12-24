# SafeDM Android (Kotlin + Jetpack Compose)

Réécriture native de `safedm-mobile/`. Plan complet et règles : [`docs/ANDROID_MIGRATION_PLAN.md`](../docs/ANDROID_MIGRATION_PLAN.md).
Design : [`DESIGN.md`](../DESIGN.md) (section V2). Produit : [`PRODUCT.md`](../PRODUCT.md).

## Prérequis

- JDK 21, Android SDK avec la plateforme `android-37.2` (`sdkmanager "platforms;android-37.2"`).
- `local.properties` avec `sdk.dir=…` (ignoré par git).

## Commandes

| Commande | Rôle |
|---|---|
| `./gradlew checkArchitecture` | Règles de dépendance entre modules + aucune couleur en dur hors du design system |
| `./gradlew test` | Tests unitaires |
| `./gradlew verifyRoborazziDebug` | Compare les composants aux captures de référence (`core/designsystem/src/test/snapshots/`) |
| `./gradlew recordRoborazziDebug` | Réenregistre les captures après un changement visuel **voulu** |
| `./gradlew :app:assemblePlayDebug` | APK de debug, saveur Play Store |
| `./gradlew :app:assembleDirectDebug` | APK de debug, saveur distribution directe |

Le build debug s'installe sous `com.safedmmobile.dev`, à côté de l'app actuelle. Le build release reprend `com.safedmmobile` pour mettre à jour l'app React Native.

## Tester sur un téléphone

Débogage sans fil (Android 11+), si le câble USB coupe pendant les transferts :

1. Sur le téléphone : Options pour les développeurs › Débogage sans fil › « Associer l'appareil avec un code d'association ».
2. `adb pair IP:port CODE` (valeurs affichées par le téléphone). Le téléphone se connecte ensuite tout seul (`adb devices`).
3. `./gradlew :app:installPlayDebug`.

Lien d'alerte : `adb shell am start -a android.intent.action.VIEW -d "safedm://alert/flooz" com.safedmmobile.dev`.

## Version pour les testeurs

`./gradlew :app:assembleDirectPreview` produit `app/build/outputs/apk/direct/preview/app-direct-preview.apk` : optimisée
comme la release (R8), mais sous l'identifiant `.dev` et la clé de debug. Parcourez toujours cette version avant de
publier : R8 peut casser ce que la version de debug ne montre pas.

## Configuration réseau

Rien n'est obligatoire : sans configuration, l'app parle au serveur de production et signale par empreinte en clair. Pour changer, ajoutez dans `local.properties` (non versionné), une propriété Gradle ou une variable d'environnement :

| Clé `local.properties` | Variable CI | Rôle |
|---|---|---|
| `safedm.apiBaseUrl` | `SAFEDM_API_BASE_URL` | URL de l'API, par ex. `http://10.0.2.2:8000/api/v1/` pour un backend local sur l'émulateur (HTTP accepté en debug uniquement) |
| `safedm.fingerprintPublicKey` | `SAFEDM_FINGERPRINT_PUBLIC_KEY` | Clé publique RSA du serveur (SPKI en base64). Elle active l'enveloppe chiffrée des signalements |
| `safedm.firebaseApiKey` | `SAFEDM_FIREBASE_API_KEY` | Active la connexion par e-mail (Firebase) |
| `safedm.fcm.projectId`, `.appId`, `.apiKey`, `.senderId` | `SAFEDM_FCM_PROJECT_ID`, `_APP_ID`, `_API_KEY`, `_SENDER_ID` | Active les notifications push (Firebase Console → Paramètres du projet → Vos applications → Android, package `com.safedmmobile`). Tous vides : pas de push, relevé des actualités toutes les 6 h |
| `safedm.intelPublicKey` | `SAFEDM_INTEL_PUBLIC_KEY` | Clé publique des mises à jour de détection. Déjà dans `gradle.properties` ; la clé privée reste hors du dépôt |
| `safedm.release.storeFile`, `.storePassword`, `.keyAlias`, `.keyPassword` | `SAFEDM_RELEASE_STORE_FILE`, `_STORE_PASSWORD`, `_KEY_ALIAS`, `_KEY_PASSWORD` | Signature de publication. Ce doit être la clé de l'app React Native (`eas credentials`), sinon Android refuse la mise à jour. Vide : release non signée |

Ne mettez jamais de clé privée ni de clé d'API serveur dans l'app.

## Ajouter un module

1. `include(":feature:xxx")` dans `settings.gradle.kts`.
2. `feature/xxx/build.gradle.kts` avec `plugins { alias(libs.plugins.safedm.android.feature) }`.
3. Suivre le format standard du plan (§2.1) et brancher `xxxGraph()` dans `app`.

## Design system

- `core/designsystem` contient les tokens (`token/`), le thème (`theme/SafeDmTheme`), les icônes (`icon/SafeDmIcons`), les composants (`component/`) et la planche de previews (`catalog/`). Il ne connaît pas le domaine : il parle en `Tone`.
- `core/ui` contient les composants qui connaissent le domaine : `SeverityBadge`, `AlertRow` et `VerdictHeader`. `Severity.tone` est le seul pont entre une gravité et une couleur.
- Dans un écran, on écrit uniquement `SafeDmTheme.colors.<rôle>` et `SafeDmTheme.type.<rôle>`. Un code couleur en dur fait échouer `checkArchitecture`.
- Les textes français utilisent l'espace fine insécable `\u202F` avant `? ! : ;`, à l'intérieur de `« »` et dans les nombres (`25\u202F000`).
- Polices embarquées sous licence OFL (`core/designsystem/licenses/`).

## Modèle de texte (LiteRT)

En plus des règles, l'app charge un petit modèle LiteRT (~0,5 Mo), `core/data/src/main/assets/text_model/`. Il ne rend
jamais un message plus sûr. Seul, il donne « Incertain », ou « Moyen » s'il est presque certain (`alert_threshold`).

Le réentraîner, depuis `safedm-backend` :

1. `scripts/build_text_dataset.py` prépare les données (sources publiques et corrections : voir son en-tête) ;
2. `scripts/train_text_model.py --data … --eval … --out …` entraîne, choisit les seuils et mesure les jeux de contrôle ;
3. `scripts/score_text_model.py`, puis `TextModelBenchmarkTest`, mesurent le moteur complet (règles + modèle) ;
4. copier `safedm_text.tflite` et `model_card.json` dans le dossier ci-dessus et mettre à jour `ATTRIBUTION.md`.

Le découpage du texte doit rester identique côté Python et Kotlin (`TextTokenizerParityTest`). Sans fichier ou avec une
autre version du découpage, l'app fonctionne avec ses règles seules.
