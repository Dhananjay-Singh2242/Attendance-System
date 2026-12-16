import React from "react";
import ReactDOM from "react-dom/client";
import App from "./App";
import "./styles.css";
import keycloak from "./auth/keycloak";
import logger from "./utils/logger";

// Errors that escape every try/catch
window.addEventListener("error", (event) => {
  logger.error(`Uncaught error: ${event.message}`, { error: event.error });
});
window.addEventListener("unhandledrejection", (event) => {
  const reason = event.reason;
  logger.error(`Unhandled promise rejection: ${reason?.message ?? reason}`, {
    error: reason instanceof Error ? reason : undefined,
  });
});

keycloak.onAuthRefreshError = () => logger.warn("Keycloak token refresh failed");
keycloak.onAuthLogout = () => logger.info("Keycloak session ended");

keycloak
  .init({
    onLoad: "login-required", // forces Keycloak login page
    checkLoginIframe: false,
    pkceMethod: "S256",
  })
  .then(() => {
    logger.debug("Keycloak initialised");
    ReactDOM.createRoot(document.getElementById("root"), {
      onUncaughtError: (error, info) =>
        logger.error(`React render crashed: ${error?.message}`, { error, componentStack: info.componentStack }),
      onRecoverableError: (error) =>
        logger.warn(`React recovered from error: ${error?.message}`, { error }),
    }).render(
      <React.StrictMode>
        <App keycloak={keycloak} />
      </React.StrictMode>
    );
  })
  .catch((err) => {
    // Not authenticated yet, so this stays in the browser console
    logger.error("Keycloak init failed", { error: err });
  });
