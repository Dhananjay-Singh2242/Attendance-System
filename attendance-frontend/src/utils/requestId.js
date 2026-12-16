// crypto.randomUUID only exists in secure contexts (https/localhost); minikube over plain
// http is not one, so fall back to getRandomValues which is available everywhere.
export function newRequestId() {
  if (typeof crypto.randomUUID === "function") return crypto.randomUUID();
  const bytes = crypto.getRandomValues(new Uint8Array(16));
  return Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
}
