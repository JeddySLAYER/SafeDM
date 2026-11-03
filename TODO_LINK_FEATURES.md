# TODO - Link/Notification Features

## 1. Surligner le vrai domaine d’un lien (lookalike detection)
- [ ] Créer un service de détection de lookalike de domaines (banques/opérateurs populaires)
- [ ] Dans LinkGateScreen, afficher "Ce lien mène vers X, pas vers le site officiel Y"
- [ ] Comparaison locale avec liste de marques

## 2. "Vérifier avec l’app" dans le menu de sélection de texte
- [ ] Ajouter une action de sélection de texte (TextContextMenu / PROCESS_TEXT)
- [ ] Créer un écran/flux pour analyser du texte depuis une autre app
- [ ] Configurer dans AndroidManifest

## 3. Pause anti-urgence
- [ ] Dans LinkGateScreen pour BLOCK/WARN à risque élevé
- [ ] Délai 5-10 secondes avant d'afficher "Ouvrir quand même"
- [ ] Cibler messages liés à argent/code/lien

## 4. Rappel sur les codes OTP
- [ ] Dans notification lors d'analyse SMS avec code
- [ ] Ajouter message "Ne donnez ce code à personne, même à un agent de l’opérateur"

## 5. Bilan hebdomadaire
- [ ] Stocker stats locales hebdomadaires
- [ ] Afficher dans HomeScreen ou un écran dédié
- [ ] Scénario le plus fréquent
