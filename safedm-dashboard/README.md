# SafeDM – dashboard d'administration

React + Vite (JavaScript). Réservé aux comptes `is_admin=true`.

```bash
npm install
cp .env.example .env
npm run dev      # http://127.0.0.1:5173 ; /api est relayé vers http://127.0.0.1:8000
npm run lint && npm test && npm run build
```

`VITE_API_BASE_URL` : adresse de l'API. Vide : `/api/v1` en développement, l'API de production sinon.

## Pages (`src/features/<domaine>/`)

| Page | Rôle | Concerne l'app Android 2.x |
| --- | --- | --- |
| Actualités | Rédiger, publier, retirer un bulletin | oui |
| Menaces, Signalements | Modération, relecture pour l'entraînement | oui |
| Vérification de liens | La même vérification que l'app | oui |
| Règles de détection | Empreintes de fichiers (oui), applications officielles (1.x seulement) | en partie |
| Guide, Textes légaux, Applications, Utilisateurs | Contenu et comptes | textes légaux |
| Entraînement, Opérations | Patch JSON à 50 caractéristiques et son déploiement | non, app 1.x seulement |

Le modèle de texte de l'app 2.x s'entraîne hors du dashboard : Entraînement → Jeux → **Exporter**, puis
`safedm-backend/scripts/train_text_model.py`. Ses règles à distance sont publiées par `scripts/publish_intel_bundle.py`.

Styles : voir [`src/styles/README.md`](src/styles/README.md).
