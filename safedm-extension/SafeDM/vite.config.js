import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

/**
 * Trois points d'entrée : la fenêtre (index.html), les paramètres (options.html) et le service worker.
 * Le dossier `extension/` (manifest, icônes) est recopié tel quel à la racine du paquet.
 * Développement : `npm run dev` reconstruit à chaque modification ; rechargez l'extension dans chrome://extensions.
 */
export default defineConfig({
  plugins: [react()],
  publicDir: "extension",
  build: {
    outDir: "build",
    emptyOutDir: true,
    rollupOptions: {
      input: {
        main: "index.html",
        options: "options.html",
        background: "src/background/background.js",
      },
      output: {
        entryFileNames: (chunk) => (chunk.name === "background" ? "background/background.js" : "assets/[name]-[hash].js"),
      },
    },
  },
});
