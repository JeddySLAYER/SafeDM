import { NavLink, Outlet, useLocation } from "react-router-dom";
import {
  BookOpen,
  BrainCircuit,
  FileText,
  Flag,
  HelpCircle,
  LayoutDashboard,
  Link2,
  LogOut,
  Megaphone,
  Settings2,
  ShieldAlert,
  ShieldCheck,
  Smartphone,
  Users,
} from "lucide-react";
import SafeDMLogo from "./SafeDMLogo";
import { useAuth } from "../context/useAuth";
import { useState } from "react";
import { HelpSheet } from "./ui";
import CommandPalette from "./CommandPalette";
import "./AdminLayout.css";

const NAV_GROUPS = [
  {
    title: "Aujourd’hui",
    links: [
      { to: "/", label: "Vue d’ensemble", end: true, icon: LayoutDashboard },
      { to: "/news", label: "Actualités", icon: Megaphone },
    ],
  },
  {
    title: "Protection",
    links: [
      { to: "/threats", label: "Menaces", icon: ShieldAlert },
      { to: "/reports", label: "Signalements", icon: Flag },
      { to: "/links", label: "Vérification de liens", icon: Link2 },
      { to: "/detection", label: "Règles de détection", icon: ShieldCheck },
    ],
  },
  {
    title: "Contenu",
    links: [
      { to: "/guide", label: "Guide", icon: BookOpen },
      { to: "/legal", label: "Textes légaux", icon: FileText },
    ],
  },
  {
    title: "Parc",
    links: [
      { to: "/users", label: "Utilisateurs", icon: Users },
      { to: "/applications", label: "Applications", icon: Smartphone },
    ],
  },
  {
    title: "Système",
    links: [
      { to: "/training", label: "Entraînement", icon: BrainCircuit },
      { to: "/operations", label: "Opérations", icon: Settings2 },
    ],
  },
];

export default function AdminLayout() {
  const { user, logout } = useAuth();
  const location = useLocation();
  const [helpOpen, setHelpOpen] = useState(false);
  const [commandsOpen, setCommandsOpen] = useState(false);
  const help = getHelpContent(location.pathname);

  return (
    <div className="admin-shell">
      <aside className="admin-sidebar" aria-label="Navigation principale">
        <div className="brand">
          <SafeDMLogo size={34} variant="full" />
        </div>
        <nav className="sidebar-nav">
          {NAV_GROUPS.map((group) => (
            <div className="sidebar-group" key={group.title}>
              <p className="sidebar-group-label">{group.title}</p>
              {group.links.map((link) => {
                const Icon = link.icon;
                return (
                  <NavLink key={link.to} to={link.to} end={link.end} className={({ isActive }) => (isActive ? "nav-link active" : "nav-link")}>
                    <Icon size={18} strokeWidth={2} aria-hidden />
                    <span>{link.label}</span>
                  </NavLink>
                );
              })}
            </div>
          ))}
        </nav>
        <div className="sidebar-footer">
          <button type="button" className="nav-link nav-help" onClick={() => setHelpOpen(true)} aria-label={`Ouvrir l’aide : ${help.title}`}>
            <HelpCircle size={18} strokeWidth={2} aria-hidden />
            <span>Aide sur cette page</span>
          </button>
          <div className="user-chip">
            <span className="user-avatar">{(user?.username || "?").slice(0, 1).toUpperCase()}</span>
            <p className="user-name">{user?.username}</p>
            <button type="button" className="icon-btn logout-btn" onClick={logout} title="Déconnexion" aria-label="Déconnexion">
              <LogOut size={17} aria-hidden />
            </button>
          </div>
        </div>
      </aside>
      <main className="admin-main">
        <div className="admin-content">
          <Outlet />
        </div>
      </main>
      <HelpSheet
        open={helpOpen}
        title={help.title}
        sections={help.sections}
        onClose={() => setHelpOpen(false)}
      />
      <CommandPalette open={commandsOpen} onOpen={() => setCommandsOpen(true)} onClose={() => setCommandsOpen(false)} />
    </div>
  );
}

function getHelpContent(pathname) {
  if (pathname === "/operations") {
    return {
      title: "Comprendre les opérations",
      sections: [
        { title: "Patches & canary", body: "Un patch est une version de modèle. Le pourcentage canary indique la part du trafic qui le teste. Approuver valide son déploiement ; Rétablir revient à la version précédente. Pas besoin de Play Store staged rollout pour l’instant." },
        { title: "Agrégation", body: "Agrège les signalements et menaces anonymes des 7 derniers jours vers un manifeste policy (seuils + statistiques). Cette action ne réentraîne pas les poids du modèle." },
        { title: "Seuils", body: "Une politique = seuils d’analyse cloud (0–100) pour une entreprise (tenant_key) et une région. Quand le client envoie ce tenant_key à /analysis, ces seuils remplacent les seuils globaux. Ordre : sûr < suspect < critique. La confiance (0–1) empêche d’affirmer SAFE trop vite." },
        { title: "Rétention & audit", body: "La rétention indique les signatures candidates au nettoyage. Le journal d’audit garde la trace des actions sensibles ; il est paginé pour rester lisible." },
      ],
    };
  }
  if (pathname === "/training") {
    return {
      title: "Du jeu de données au téléphone",
      sections: [
        { title: "1. Préparer le jeu", body: "Un jeu est une liste de messages étiquetés : message et expected (bénin ou malveillant). L’onglet Ajouter importe CSV/JSON. Depuis Signalements, utilisez Lire et annoter, lisez le texte complet, choisissez son label et enregistrez-le dans la file en base. Créez ensuite un jeu depuis cette file. Un signalement par empreinte seule n’a pas de texte et ne peut pas être entraîné. FastText reste un outil de parité/tests, pas le pipeline canary." },
        { title: "Supprimer les données d’entraînement", body: "Dans Jeux, Supprimer enlève le jeu, les entraînements liés et leurs fichiers locaux. Dans Résultats, Supprimer enlève seulement cet entraînement et ses fichiers. Cette suppression ne retire pas un patch déjà publié en canary." },
        { title: "2. Lancer l’entraînement", body: "Calcule un patch JSON à poids entiers (même format que le téléphone en OTA) et des métriques. Un entraînement « publiable » exige rappel ≥ 60 % et faux positifs ≤ 10 % au seuil opérationnel." },
        { title: "Métriques clés", body: "Rappel = menaces correctement détectées. Faux positifs = messages sains alertés à tort. Précision = part des alertes vraiment dangereuses. Faux négatifs = menaces manquées. La matrice TN/FP/FN/TP compte ces cas. CV folds = plis de validation croisée (pas le score d’entraînement)." },
        { title: "Caractéristiques (features)", body: "Chaque message devient ~50 signaux entiers (URL suspecte, urgence, OTP, etc.). Le modèle pondère ces features. L’onglet Tester montre celles qui poussent le plus le score." },
        { title: "Tester en local", body: "Onglet Tester : coller un SMS et évaluer contre un entraînement ou le manifeste canary. C’est la décision entière du patch JSON, pas le TFLite float bundlé dans l’APK." },
        { title: "Pousser puis activer", body: "« Pousser vers le canary » met le modèle à 0 % (en attente). Dans Opérations, Approuver avec un % pour l’envoyer aux téléphones. Rétablir le retire." },
      ],
    };
  }
  if (pathname === "/reports") {
    return {
      title: "Relire les signalements",
      sections: [
        { title: "Ouvrir le contenu", body: "Dans Actions, choisissez Lire et annoter pour afficher le texte complet quand il a été stocké. Les signalements par empreinte affichent leur statut mais aucun texte récupérable." },
        { title: "Enregistrer un label", body: "Après lecture, choisissez Bénin ou Malveillant, puis Enregistrer le label en base. La file est conservée côté serveur. Le fait qu’un message ait été signalé ne décide pas de son label." },
        { title: "Créer le jeu", body: "La file en haut de page liste les messages relus. Donnez un nom puis Créer un jeu. Il apparaîtra dans Entraînement → Jeux. Les messages identiques sont regroupés ; des labels contradictoires doivent être corrigés." },
      ],
    };
  }
  if (pathname === "/news") {
    return {
      title: "Publier une actualité",
      sections: [
        { title: "Brouillon, publication, retrait", body: "Rien n’est visible dans l’app avant la publication. Retirer une actualité la fait disparaître des téléphones à leur prochain relevé." },
        { title: "Notification immédiate", body: "Sans notification push, les téléphones relèvent les actualités toutes les 6 heures. Avec la case cochée, le serveur prévient les téléphones tout de suite. Réservez-la aux arnaques en cours." },
        { title: "Niveaux", body: "« À savoir » ne notifie jamais. « Arnaque en cours » notifie discrètement. « Agir maintenant » notifie avec son et priorité haute." },
      ],
    };
  }
  if (pathname === "/links") {
    return {
      title: "Vérifier un lien",
      sections: [
        { title: "Trois couches", body: "Le lien est comparé à plusieurs sources de réputation (communauté SafeDM, VirusTotal, Google Safe Browsing, URLhaus, OpenPhish), puis la page est lue par le serveur sans que personne ne l’ouvre : formulaire de mot de passe, imitation d’une marque, redirections, téléchargement." },
        { title: "Aucun signal n’est pas « sûr »", body: "Il faut au moins deux sources qui répondent et une page lue sans piège pour conclure « Aucun signal ». Sinon : « Impossible de confirmer »." },
      ],
    };
  }
  if (pathname === "/applications") {
    return {
      title: "Catalogue des applications",
      sections: [
        { title: "À quoi sert la liste", body: "Chaque ligne est une application Android que le téléphone peut surveiller. Le nom est celui affiché. Le package est l’identifiant Android, par exemple com.whatsapp." },
        { title: "Activée ou non", body: "Une application désactivée reste dans le catalogue, mais n’est plus proposée à la surveillance. La supprimer l’enlève du catalogue." },
        { title: "Ajouter", body: "Le bouton Ajouter ouvre une fiche. Rien n’est créé tant que vous n’enregistrez pas." },
      ],
    };
  }
  if (pathname === "/legal") {
    return {
      title: "Politiques affichées dans l'app",
      sections: [
        { title: "Deux textes", body: "La confidentialité et les conditions sont lues dans l'application au login, puis à nouveau quand quelqu'un accepte une analyse en ligne." },
        { title: "Nouvelle version", body: "Enregistrer un texte modifié augmente la version. Les téléphones redemandent l'accord." },
      ],
    };
  }
  if (pathname === "/guide") {
    return {
      title: "Rédiger un guide",
      sections: [
        { title: "Catégories", body: "Une catégorie regroupe plusieurs articles dans le guide mobile, par exemple Phishing ou SMS." },
        { title: "Brouillon et publication", body: "Décochez Publier immédiatement pour travailler en brouillon. Un brouillon reste invisible dans le guide public jusqu’à sa publication." },
        { title: "Aperçu", body: "L’onglet Aperçu montre la mise en forme du contenu avant l’enregistrement. Les titres Markdown et les listes sont rendus comme dans le guide." },
      ],
    };
  }
  if (pathname === "/") {
    return {
      title: "Lire les statistiques",
      sections: [
        { title: "Cartes", body: "Les cartes résument les utilisateurs, signalements, menaces et performances du modèle sur les données disponibles." },
        { title: "Fournisseurs", body: "Cette zone indique quels fournisseurs d’analyse sont configurés. Mode démo signifie que les réponses simulées sont utilisées." },
        { title: "Tendance", body: "Le graphique compare signalements et menaces sur les sept derniers jours." },
      ],
    };
  }
  return {
    title: "Naviguer dans SafeDM",
    sections: [
      { title: "Menaces et signalements", body: "Utilisez Menaces pour modérer les résultats détectés et Signalements pour traiter les remontées anonymisées." },
      { title: "Link Gate et applications", body: "La Porte de liens journalise les décisions de liens. Applications gère le catalogue des applications prises en charge." },
      { title: "Utilisateurs", body: "La page Utilisateurs affiche les comptes et leur statut d’administration." },
    ],
  };
}
