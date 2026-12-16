// Dates ("2026-12-16") are calendar days, so they are formatted in UTC to avoid shifting by a day.
// Times are instants and are shown in the office time zone the API reports.
const day = (options) => {
  const formatter = new Intl.DateTimeFormat("en-IN", { ...options, timeZone: "UTC" });
  return (date) => formatter.format(new Date(`${date}T00:00:00Z`));
};

export const formatLongDate = day({ weekday: "long", day: "numeric", month: "long", year: "numeric" });
export const formatDate = day({ weekday: "short", day: "numeric", month: "short", year: "numeric" });
export const formatShortDate = day({ day: "numeric", month: "short" });
const formatMonthDate = day({ month: "long", year: "numeric" });
export const formatMonth = (month) => formatMonthDate(`${month}-01`);

export const formatTime = (instant, timeZone) =>
  instant
    ? new Intl.DateTimeFormat("en-IN", { hour: "numeric", minute: "2-digit", timeZone }).format(new Date(instant))
    : "–";

/** "HH:mm" for a time input, empty when there is no time */
export const toTimeInput = (instant, timeZone) =>
  instant
    ? new Intl.DateTimeFormat("en-GB", { hour: "2-digit", minute: "2-digit", timeZone }).format(new Date(instant))
    : "";

export const formatMinutes = (total) => {
  const hours = Math.floor(total / 60);
  const minutes = total % 60;
  if (!hours) return `${minutes}m`;
  return minutes ? `${hours}h ${minutes}m` : `${hours}h`;
};

export const shiftMonth = (month, by) => {
  const [year, number] = month.split("-").map(Number);
  return new Date(Date.UTC(year, number - 1 + by, 1)).toISOString().slice(0, 7);
};

export const shiftDate = (date, by) => {
  const shifted = new Date(`${date}T00:00:00Z`);
  shifted.setUTCDate(shifted.getUTCDate() + by);
  return shifted.toISOString().slice(0, 10);
};

/** Today on this device, as yyyy-mm-dd */
export const localToday = () => new Date().toLocaleDateString("en-CA");
