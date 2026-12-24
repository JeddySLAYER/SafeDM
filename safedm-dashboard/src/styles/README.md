# Styles

Plus de feuille unique : chaque morceau de CSS vit près de ce qu'il habille.

| Fichier | Rôle |
| --- | --- |
| `tokens.css` | Jetons : primitives (`--palette-*`, rayons, ombres, polices) puis sémantiques (`--text`, `--surface`, `--blue`, `--danger`…). Seul endroit où une couleur s'écrit en dur. |
| `base.css` | Réinitialisation et éléments nus (`body`, `h1`, `table`, `input`…), animations. |
| `ui-*.css` | Composants communs, par famille : boutons, formulaires, tableaux/cartes, retours (alertes, chargements), fenêtres. `ui-shared.css` : le reste partagé entre pages. |
| `components/*.css` | Un fichier par composant de coque (`AdminLayout`, `CommandPalette`), importé par son `.jsx`. |
| `features/<domaine>/<domaine>.css` | Styles propres à une page, importés par ses `.jsx` (chargés avec la page, en chargement différé). |

Règles : un composant lit des jetons, jamais une couleur brute ; une classe utilisée par une seule page va dans le CSS de cette page ; un thème se fait en redéfinissant les jetons sémantiques sous `[data-theme="…"]`, sans toucher aux composants.
