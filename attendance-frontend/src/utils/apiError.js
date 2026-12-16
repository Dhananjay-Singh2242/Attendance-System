/** Text to show the user for a failed API call, with one line per invalid field */
export const getErrorMessage = (err, fallback) => {
  if (!err.response) return "Can't reach the server. Check your connection and try again.";
  const data = err.response.data;
  if (typeof data === "string" && data && !data.startsWith("<")) return data;
  if (data?.details) return Object.values(data.details).join(". ");
  return data?.message || fallback;
};
