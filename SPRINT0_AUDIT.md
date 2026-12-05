# Sprint 0 - Audit Security Center

## Objectif
Évaluer faisabilité sans implémentation.

## 1) Mobile - Points clés
- Expo 52, RN 0.76.9
- TFLite local + mise à jour modèle existante
- Link Gate déjà présent
- Notifications + alertsStore
- Navigation existante

## 2) Backend - Points clés
- FastAPI + SQLAlchemy + Alembic
- /models/latest + /models/ack avec manifeste signé
- /analysis/link existant
- /reports avec fingerprint
- Système de rollout/canary
- Possibilité d'étendre pour listes/règles

## 3) Dashboard Admin
- À vérifier pour ajout gestion listes/règles

## Questions à trancher
- VPN DNS: Play Store ok? Batterie?
- QR/fichiers/APK: permissions
- Fuites email: vie privée

