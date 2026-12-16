import { useEffect } from "react";
import useApi from "../hooks/useApi";
import { REQUESTS_CHANGED } from "../utils/events";

/** Requests waiting for an admin, shown in the navigation */
const PendingCount = () => {
  const { data, reload } = useApi("/api/admin/requests");

  useEffect(() => {
    const timer = setInterval(reload, 60_000);
    window.addEventListener(REQUESTS_CHANGED, reload);
    return () => {
      clearInterval(timer);
      window.removeEventListener(REQUESTS_CHANGED, reload);
    };
  }, [reload]);

  const count = data ? data.leaves.length + data.corrections.length : 0;
  return count > 0 && <span className="nav-count">{count}<span className="sr-only"> waiting</span></span>;
};

export default PendingCount;
