import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import "@fontsource-variable/inter";
import "@fontsource-variable/archivo/wdth.css";
import "./styles/tokens.css";
import "./styles/base.css";
import "./styles/ui-buttons.css";
import "./styles/ui-forms.css";
import "./styles/ui-data-display.css";
import "./styles/ui-feedback.css";
import "./styles/ui-overlays.css";
import "./styles/ui-shared.css";
import App from "./App.jsx";

createRoot(document.getElementById("root")).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
