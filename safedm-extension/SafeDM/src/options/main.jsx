import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import "@fontsource-variable/inter";
import "@fontsource-variable/archivo/wdth.css";
import "../styles/tokens.css";
import "../styles/base.css";
import "../styles/options.css";
import Options from "./Options.jsx";

createRoot(document.getElementById("root")).render(
  <StrictMode>
    <Options />
  </StrictMode>,
);
