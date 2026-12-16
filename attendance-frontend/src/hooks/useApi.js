import { useCallback, useEffect, useState } from "react";
import api from "../api/apiClient";
import logger from "../utils/logger";
import { getErrorMessage } from "../utils/apiError";

/**
 * Loads a GET endpoint and reloads it when the user returns to the tab. While a new url loads,
 * `data` is still the previous answer and `loading` is true.
 */
const useApi = (url) => {
  const [version, setVersion] = useState(0);
  const [result, setResult] = useState({ key: null, data: null, error: null });
  const key = `${version} ${url}`;

  const reload = useCallback(() => setVersion((v) => v + 1), []);

  useEffect(() => {
    let current = true;
    api
      .get(url)
      .then((res) => current && setResult({ key, data: res.data, error: null }))
      .catch((err) => {
        logger.warn("Loading page data failed", { error: err });
        if (current) {
          setResult((previous) => ({ ...previous, key, error: getErrorMessage(err, "Loading failed. Try again.") }));
        }
      });
    return () => {
      current = false;
    };
  }, [url, key]);

  useEffect(() => {
    const onVisible = () => document.visibilityState === "visible" && reload();
    document.addEventListener("visibilitychange", onVisible);
    return () => document.removeEventListener("visibilitychange", onVisible);
  }, [reload]);

  return { data: result.data, error: result.error, loading: result.key !== key, reload };
};

export default useApi;
