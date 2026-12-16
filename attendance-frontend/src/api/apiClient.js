import axios from "axios";
import keycloak from "../auth/keycloak";
import logger from "../utils/logger";
import { newRequestId } from "../utils/requestId";

// Empty baseURL when served from same host (e.g. minikube service); set VITE_API_BASE_URL for local dev proxy
const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? "",
});

api.interceptors.request.use(
  async (config) => {
    // Same id appears in the backend logs, so a failed call can be traced end to end
    config.headers["X-Request-Id"] = newRequestId();

    if (keycloak?.authenticated) {
      try {
        await keycloak.updateToken(30);
      } catch (err) {
        logger.warn("Token refresh failed before API call", { error: err });
        throw err;
      }

      config.headers.Authorization = `Bearer ${keycloak.token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const config = error.config ?? {};
    const status = error.response?.status;
    const context = {
      method: config.method?.toUpperCase(),
      // Query strings can contain search terms (emails); log the path only
      path: config.url?.split("?")[0],
      status,
      requestId: error.response?.headers?.["x-request-id"] ?? config.headers?.["X-Request-Id"],
      errorCode: error.response?.data?.errorCode,
    };

    if (!error.response) {
      // Never reached the server, so the backend has no record of it: report it
      logger.error(`API request failed without response: ${error.message}`, context);
    } else if (status >= 500) {
      // Already logged server-side under the same requestId
      logger.error("API request failed", context, { report: false });
    } else {
      // 4xx are expected outcomes (validation, already checked in, etc.)
      logger.info("API request rejected", context);
    }
    return Promise.reject(error);
  }
);

export default api;
