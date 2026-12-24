---
name: SafeDM
description: Un garde-fou calme qui aide à repérer arnaques et liens suspects sans alarme inutile
colors:
  ink: "#0B2545"
  body: "#3D4A5C"
  sub: "#5B6676"
  sky: "#DCEBFD"
  mist: "#EFF5FC"
  rule: "#E3E8EF"
  blue-signal: "#2F8AF2"
  blue-soft: "#F0F7FF"
  blue-200: "#B8D7FA"
  blue-600: "#1D6FD1"
  blue-800: "#14549E"
  gris-ardoise: "#F2F4F7"
  surface: "#FFFFFF"
  surface-muted: "#EEF2F6"
  border: "#E4E7EC"
  border-subtle: "#F2F4F7"
  text-primary: "#101828"
  text-secondary: "#667085"
  text-muted: "#98A2B3"
  danger-text: "#B42318"
  danger-soft: "#FEF3F2"
  danger: "#F04438"
  success-text: "#027A48"
  success-soft: "#ECFDF3"
  success: "#12B76A"
  warning-text: "#B54708"
  warning-soft: "#FFFAEB"
  risk-low-bg: "#027A48"
  risk-medium-bg: "#1D6FD1"
  risk-high-bg: "#344054"
  risk-critical-bg: "#B42318"
  risk-unknown-bg: "#F2F4F7"
typography:
  display:
    fontFamily: "Archivo"
    fontWeight: 800
    fontStretch: "87.5%"
    fontSize: "40px"
    lineHeight: 1.0
    letterSpacing: "-0.01em"
  brand:
    fontSize: "26px"
    fontWeight: 700
    letterSpacing: "-0.3px"
  title:
    fontSize: "26px"
    fontWeight: 700
    lineHeight: 34
    letterSpacing: "-0.4px"
  section:
    fontSize: "13px"
    fontWeight: 700
    letterSpacing: "0.4px"
    textTransform: "uppercase"
  body:
    fontSize: "15px"
    fontWeight: 400
    lineHeight: 22
  label:
    fontSize: "15px"
    fontWeight: 600
  caption:
    fontSize: "13px"
    fontWeight: 400
    lineHeight: 18
rounded:
  sm: "10px"
  md: "14px"
  lg: "18px"
  xl: "24px"
  card: "28px"
  panel: "32px"
  pill: "999px"
spacing:
  xs: "4px"
  sm: "8px"
  md: "16px"
  lg: "24px"
  xl: "32px"
  xxl: "40px"
components:
  button-primary:
    backgroundColor: "{colors.blue-600}"
    textColor: "{colors.surface}"
    rounded: "{rounded.pill}"
    padding: "16px 20px"
  button-outline:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.blue-600}"
    rounded: "{rounded.pill}"
    padding: "16px 20px"
  button-ghost:
    backgroundColor: "transparent"
    textColor: "{colors.blue-600}"
    rounded: "{rounded.pill}"
    padding: "16px 20px"
  risk-badge:
    backgroundColor: "{colors.risk-low-bg}"
    textColor: "{colors.surface}"
    rounded: "{rounded.pill}"
    padding: "4px 10px"
  screen-header:
    backgroundColor: "transparent"
    textColor: "{colors.text-primary}"
    rounded: "{rounded.sm}"
    padding: "8px 0"
---

# Design System: SafeDM

## V2 : Gardien Calme × optimisme pratique

Évolution de décembre 2026, inspirée de la clarté et de l'énergie de Wise, mais **sans vert** : le bleu SafeDM reste la seule couleur de marque. On garde le calme et la décision en héros ; on ajoute de l'assurance, de la chaleur et des objets utiles.

- **Fond blanc** (`#FFFFFF`). Les cartes deviennent des aplats « brume » (`#EFF5FC`) sans bordure, avec un rayon de 28 px (32 px pour les grands panneaux).
- **Champ « ciel »** (`#DCEBFD`) en ouverture d'écran (Accueil, Bienvenue, Guide) : la promesse est posée au-dessus d'un objet utile (la boîte Vérifier). Sur ce champ, le texte et le bouton sont en encre, jamais en bleu (`#1D6FD1` sur ciel = 3,9:1).
- **Encre bleu nuit** (`#0B2545`) pour les titres, les filtres actifs et le bouton « encre » (fond encre, texte blanc), en alternative au bouton primaire bleu.
- **Titres d'affichage :** Archivo ExtraBold condensé (800, largeur 87,5 %, interlignage 1,0), en phrase normale avec un point final (« Vous êtes protégé. »). Jamais tout en majuscules. Texte courant en Inter (Roboto en repli).
- **Capsules de résultat :** pilules blanches avec un disque de 28 px et un fait court (« 3 applications surveillées »).
- **Icônes :** symbole encre sur disque pâle de 40 à 48 px.
- **Listes à filets** 1 px (`#E3E8EF`) au lieu de cartes bordées empilées.
- **Une seule ombre :** `0 6px 20px rgba(11,37,69,0.08)`, réservée à l'objet de travail flottant (boîte Vérifier) et aux feuilles.
- **Danger :** l'en-tête d'un verdict Critique devient un champ `#FEF3F2` avec un texte `#7A271A`. C'est le seul endroit où le rouge couvre une zone.
- **Recherche appliquée :**
  - action sûre en bouton plein et échappatoire en petit lien (opinionated design) ;
  - alertes actives pour le niveau Critique ;
  - entraînement quotidien « Arnaque ou pas ? » plutôt que des astuces, car les conseils génériques n'aident pas ;
  - l'expéditeur affiché comme indice concret.

## Overview

**Creative North Star: "Le Gardien Calme"**

SafeDM est un garde-fou discret. Plutôt que de crier, il éclaire la décision : sur l'écran de résultat, **la décision en héros** prime sur le score. Le design privilégie une hiérarchie calme, un vocabulaire factuel et des actions sûres clairement identifiées. L'objectif est l'accompagnement, pas l'alarmisme.

**Key Characteristics:**
- **Décision en héros :** Le verdict guide l'utilisateur, avec le score relégué en métadonnée.
- **Calme par défaut :** Fond blanc, aplats brume et champ ciel (V2), pas de fond noir.
- **Rouge à l'usage :** Le rouge est réservé aux états de décision/danger, jamais utilisé comme toile.
- **Surface-tonale :** La profondeur vient des aplats, bordures 1px et pastilles teintées, sans ombres décoratives.

## Colors

### Primary
- **Bleu Signal** (`#2F8AF2`): Couleur de marque (logo, icônes actives, pastilles et indicateurs sans texte). Jamais en fond derrière du texte blanc (3,48:1).
- **Bleu 600** (`#1D6FD1`): Remplissage du bouton primaire, liens et texte d'action (4,95:1 avec le blanc).

### Neutral
- **Gris Ardoise** (`#F2F4F7`): Toile de fond de l'application.
- **Surface** (`#FFFFFF`): Cartes, formulaires, en-têtes.
- **Surface Muted** (`#EEF2F6`): Zones secondaires discrètes.
- **Border / Border Subtle** (`#E4E7EC` / `#F2F4F7`): Séparations subtiles.
- **Text Primary** (`#101828`): Texte principal.
- **Text Secondary** (`#667085`): Métadonnées, sections.
- **Text Muted** (`#98A2B3`): Indications tertiaires.

### Semantic
- **Danger Text / Soft / Base** (`#B42318` / `#FEF3F2` / `#F04438`): Risque confirmé. `Danger Text` est privilégié sur fond pastel pour un contraste suffisant.
- **Success Text / Soft / Base** (`#027A48` / `#ECFDF3` / `#12B76A`): État sûr / confirmé.
- **Bleu Soft / 600 / 800** (`#F0F7FF` / `#1D6FD1` / `#14549E`): Zones d'information/suspicion, icônes et actions discrètes.

### Risk Badges
Aplats pleins, texte blanc, libellé toujours présent (jamais la couleur seule).
- **Sûr / Faible** (`#027A48`)
- **Incertain** (`#F2F4F7`, texte `#475467`) : confiance trop basse pour conclure. Jamais affiché comme « Moyen ».
- **Moyen** (`#1D6FD1`)
- **Élevé** (`#344054`) : niveau sans hurler en rouge.
- **Critique** (`#B42318`) : seul niveau en rouge plein (vol d'identifiants, demande de PIN, transfert d'argent).

`#12B76A` et `#2F8AF2` restent réservés aux points et barres sans texte.

## Typography

**Police :** Police système (sans famille déclarée dans les tokens). Poids typiques 400/600/700.

### Hierarchy
- **Brand** (700, 26px, -0.3px): Logo/marque dans certains contextes.
- **Title** (700, 26px, -0.4px, line-height 34): Titres d'écran.
- **Section** (700, 13px, 0.4px, uppercase): En-têtes de section (« Ce qui a été repéré », « Ce qu'il faut faire »).
- **Body** (400, 15px, line-height 22): Corps de texte.
- **Label** (600, 15px): Labels de boutons/formulaires.
- **Caption** (400, 13px, line-height 18): Métadonnées, labels de lien.

## Layout

- **Toile :** `canvas: #F2F4F7`, contenu dans `Screen` avec padding horizontal 24px, padding vertical 12–32px.
- **Sections :** Listes de lignes (`reasonRow`, `recRow`) plutôt que cartes web imbriquées.
- **Bannières URL :** Séparées du corps, actionnables, avec actions natives (`Copier`/`Partager`).
- **Grille :** Empilement vertical fluide, espacement via `spacing` (xs/sm/md/lg/xl/xxl).

## Elevation & Depth

**Règle :** Plat + surfaces tonales. Pas d'ombres décoratives. La profondeur est créée par :
- Couche de fond (`canvas`) vs surface (`white`)
- Bordures 1px (`border`/`borderSubtle`)
- Pastilles teintées (`levelTint`, bannières URL colorées)
- Cercles/icônes à fond pastel

## Shapes

- **Bords arrondis :** `sm:10px` (champs), `md:14px` (cartes/bannières), `lg:18px` (héros), `xl:24px`, `pill:999px` (boutons, pastilles).
- **Langage formel sobre :** Coins adoucis cohérents, pas de coins très anguleux ni de formes organiques.

## Components

### Buttons
- **Primary** (pill, `Bleu 600`, texte blanc) : Action principale.
- **Outline** (pill, fond blanc, bordure `#B8D7FA`, texte `Bleu 600`) : Action secondaire.
- **Ghost** (transparent, texte `Bleu 600`) : Action discrète/tertaire.
- **Dark** (pill, fond noir) : Usage restreint.

### RiskBadge
Pastille pill avec `colors.risk` par niveau. Le niveau « Élevé » utilise un fond gris foncé (`#344054`) pour éviter un effet « alerte » permanent.

### Screen / ScreenHeader
- **Screen** : `SafeAreaView` + `KeyboardAvoidingView`, fond `canvas`, scroll optionnel.
- **ScreenHeader** : Flèche retour centrée avec titre centré (gras). Réutilisé sur les écrans de vérification de lien.

### Bannières URL
Cartes teintées selon le verdict (`dangerSoft` pour malicieux, `blueSoft` pour suspect, fond blanc + bordure pour neutre). La bande entière est cliquable vers `LinkGate` ; les actions `Copier`/`Partager` sont placées sous la bande (alignées, discrètes).

### Verdict Card (AnalysisResultScreen)
Carte héros centrée : pastille/icône teintée par niveau, **décision en phrases calmes** (`riskDecision`), description, `RiskBadge` + score en métadonnée secondaire. Pas d'anneau de score proéminent.

### LinkGateScreen
État BLOCK : héros centré sobre, carte avec `RiskBadge` + raisons + VT, `Ne pas ouvrir` en primaire, `Signaler` en outline, « J'ai compris le risque. Ouvrir quand même. » en lien discret hors zone pouce (confirmé par dialogue avant ouverture/signalement). Actions `Copier`/`Partager` disponibles.

## Plateforme et navigation (V2)

- **Material 3** gouverne structure et interactions (cible Kotlin + Jetpack Compose). La marque passe par le thème : `primary = #1D6FD1`, `background = #F2F4F7`, `surface = #FFFFFF`, `outline = #E4E7EC`, `error = #B42318`.
- **Polices :** Archivo (affichage, embarquée, ExtraBold condensé) et Inter (texte, embarquée), Roboto en repli. Tailles en sp. Correspondance M3 : displaySmall = Archivo 40/40, headlineMedium = Archivo 32/34, titleLarge = Inter 18/600, bodyLarge = Inter 16/24, labelLarge = Inter 16/600, bodyMedium = Inter 14/20.
- **Navigation :** une barre de 4 destinations (Accueil · Alertes · Guide · Réglages). L'action « Vérifier » est le bouton primaire de l'accueil ; il ouvre une feuille avec quatre choix (message, lien, QR, fichier). Retour système et geste prédictif respectés.
- **En-têtes :** les écrans de premier niveau ont un grand titre aligné à gauche, et les écrans enfants une barre supérieure M3 small (flèche à gauche, titre à gauche). Plus de titre centré façon iOS.
- **Icônes :** Material Symbols Rounded, trait 2 dp, taille 24. Aucun emoji.
- **États :** pressed = calque 8 %, disabled = 38 %, focus = contour 2 dp `#1D6FD1`. Chargement par squelettes. Chaque erreur nomme la cause et propose « Réessayer ».
- **Mouvement :** 150–250 ms, fondu ou axe partagé. Haptique seulement sur un verdict Critique ou Élevé et à la confirmation d'un signalement. Le réglage système « Supprimer les animations » est respecté.
- **Thème sombre :** pas en v1. Le logo noir n'a pas encore de variante claire ; décision à revoir quand cette variante existera.
- **Vocabulaire :** aucun terme interne (noms de modèles, « Jev », confiance brute 0.41) dans l'interface. On écrit « Incertain » plutôt qu'un pourcentage.

## Do's and Don'ts

### Do:
- **Do** Mettre la décision en héros ; reléguer le score en métadonnée.
- **Do** Utiliser des bannières teintées + actions discrètes pour les URLs.
- **Do** Confirmer avant d'ouvrir malgré un risque ou de signaler.
- **Do** Préférer `dangerText` sur fond `dangerSoft` plutôt qu'un fond rouge plein.
- **Do** Garder la toile claire (blanc, aplats brume `#EFF5FC`, champ ciel `#DCEBFD`).

### Don't:
- **Don't** Utiliser un fond noir ou des dégradés alarmistes.
- **Don't** Afficher « DANGEROUS » en majuscules brut comme titre principal.
- **Don't** Placer l'échappatoire « Ouvrir quand même » dans la zone pouce en priorité sur « Ne pas ouvrir ».
- **Don't** Créer des cartes web empilées sans hiérarchie.
- **Don't** Utiliser le rouge comme couleur de toile ou comme accent permanent.
