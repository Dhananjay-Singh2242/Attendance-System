import keycloak from "../auth/keycloak";

/*
 * Central logger for the app. Use this instead of console.* (enforced by ESLint).
 *
 * - Console: everything in dev; only warn/error in production builds.
 *   Override with VITE_LOG_LEVEL=debug|info|warn|error.
 * - Remote: warn/error are sent to the backend (/api/logs/client) so they show up in the
 *   same log stream as server logs. On by default in production, VITE_REMOTE_LOGGING=true|false
 *   to override. Throttled and de-duplicated so a render loop cannot flood the server.
 *
 * Never pass tokens, passwords or emails in the context object.
 */

const LEVELS = { debug: 10, info: 20, warn: 30, error: 40 };

const minLevel =
  LEVELS[import.meta.env.VITE_LOG_LEVEL] ??
  (import.meta.env.PROD ? LEVELS.warn : LEVELS.debug);

const remoteEnabled =
  import.meta.env.VITE_REMOTE_LOGGING != null
    ? import.meta.env.VITE_REMOTE_LOGGING === "true"
    : import.meta.env.PROD;

const REMOTE_URL = `${import.meta.env.VITE_API_BASE_URL ?? ""}/api/logs/client`;
const MAX_REPORTS_PER_MINUTE = 10;
let windowStart = Date.now();
let reportsInWindow = 0;
const recentMessages = new Set();

function allowReport(key) {
  const now = Date.now();
  if (now - windowStart > 60_000) {
    windowStart = now;
    reportsInWindow = 0;
    recentMessages.clear();
  }
  if (reportsInWindow >= MAX_REPORTS_PER_MINUTE || recentMessages.has(key)) return false;
  reportsInWindow += 1;
  recentMessages.add(key);
  return true;
}

function report(level, message, context) {
  // Unauthenticated reports would be rejected by the API; keep those console-only.
  if (!remoteEnabled || !keycloak?.authenticated) return;
  if (!allowReport(`${level}:${message}`)) return;

  const err = context?.error;
  const body = {
    level: level.toUpperCase(),
    message: String(message).slice(0, 1000),
    stack: err?.stack ? String(err.stack).slice(0, 4000) : undefined,
    page: window.location.pathname.slice(0, 500),
    requestId: context?.requestId,
  };

  // Plain fetch, not the axios instance: a failing report must not trigger another report.
  fetch(REMOTE_URL, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${keycloak.token}`,
    },
    body: JSON.stringify(body),
    keepalive: true,
  }).catch(() => {});
}

/** Accepts either a context object or an Error as the second argument. */
function normalize(context) {
  if (context instanceof Error) return { error: context };
  return context ?? {};
}

function log(level, message, context, options = {}) {
  const ctx = normalize(context);
  if (LEVELS[level] >= minLevel) {
    const line = `${new Date().toISOString()} ${level.toUpperCase()} ${message}`;
    // eslint-disable-next-line no-console
    console[level === "debug" ? "log" : level](line, ...(Object.keys(ctx).length ? [ctx] : []));
  }
  // HTTP errors are already reported once by the api interceptor (and 5xx by the server itself).
  const alreadyReported = ctx.error?.isAxiosError;
  if (LEVELS[level] >= LEVELS.warn && options.report !== false && !alreadyReported) {
    report(level, message, ctx);
  }
}

const logger = {
  debug: (message, context) => log("debug", message, context),
  info: (message, context) => log("info", message, context),
  warn: (message, context, options) => log("warn", message, context, options),
  error: (message, context, options) => log("error", message, context, options),
};

export default logger;
