import api from "../api/apiClient";

/** Saves an API response as a file. A plain link can't do this, because the API needs the login token. */
export const download = async (url, fileName) => {
  const { data } = await api.get(url, { responseType: "blob" });
  const href = URL.createObjectURL(data);
  const link = document.createElement("a");
  link.href = href;
  link.download = fileName;
  link.click();
  URL.revokeObjectURL(href);
};
