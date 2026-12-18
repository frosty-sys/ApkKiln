import React from "react";
import ReactDOM from "react-dom/client";
import App from "./App.tsx";
import { ModuleFaultBoundary } from "./components/ModuleFaultBoundary.tsx";
import "./index.css";

ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <ModuleFaultBoundary moduleName="ApkKilnShell">
      <App />
    </ModuleFaultBoundary>
  </React.StrictMode>
);
