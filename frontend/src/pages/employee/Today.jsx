import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../../api/apiClient";
import LoadState from "../../components/LoadState";
import MonthSummary from "../../components/MonthSummary";
import SessionList from "../../components/SessionList";
import useApi from "../../hooks/useApi";
import { getErrorMessage } from "../../utils/apiError";
import { formatLongDate, formatMinutes, formatMonth, formatShortDate, formatTime } from "../../utils/format";

const useNow = () => {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 10_000);
    return () => clearInterval(timer);
  }, []);
  return now;
};

const Today = () => {
  const { data, error, reload } = useApi("/api/attendance/me");
  const [saving, setSaving] = useState(false);
  const [actionError, setActionError] = useState(null);
  const now = useNow();

  if (!data) return <LoadState error={error} onRetry={reload} />;

  const { todayAttendance: today, timeZone, summary } = data;
  const working = today.status === "WORKING";
  const openSession = today.sessions.find((session) => !session.checkOut);
  const liveMinutes = openSession ? Math.max(0, Math.floor((now - new Date(openSession.checkIn)) / 60_000)) : 0;
  const missed = data.days.filter((day) => day.status === "MISSED_CHECKOUT");

  const submit = async () => {
    setSaving(true);
    setActionError(null);
    try {
      await api.post(working ? "/api/attendance/check-out" : "/api/attendance/check-in");
    } catch (err) {
      setActionError(getErrorMessage(err, working ? "Check-out failed. Try again." : "Check-in failed. Try again."));
    } finally {
      setSaving(false);
      reload();
    }
  };

  let statusLine = "You haven't checked in yet";
  if (today.status === "ON_LEAVE") statusLine = "You're on leave today";
  if (working) statusLine = `Checked in at ${formatTime(openSession.checkIn, timeZone)}`;
  else if (today.status === "CHECKED_OUT") statusLine = `Checked out at ${formatTime(today.lastCheckOut, timeZone)}`;

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Today</h1>
          <p className="muted">{formatLongDate(data.today)}</p>
        </div>
      </div>

      {error && <LoadState error={error} onRetry={reload} />}
      {missed.length > 0 && (
        <div className="notice">
          <span>
            Check-out missing on {missed.map((day) => formatShortDate(day.date)).join(", ")}. Those hours aren't counted.
          </span>
          <Link to={`/requests?correct=${missed[0].date}`}>Request a correction</Link>
        </div>
      )}

      <div className="today-layout">
        <section className={`panel clock${working ? " is-working" : ""}`}>
          <p className="clock-status">{statusLine}</p>
          <p className="clock-time">{formatMinutes(today.workedMinutes + liveMinutes)}</p>
          <p className="clock-caption">worked today</p>
          <button type="button" className="btn btn-primary btn-large" disabled={saving} onClick={submit}>
            {working ? "Check out" : "Check in"}
          </button>
          {actionError && <p className="field-error" role="alert">{actionError}</p>}
        </section>

        <section className="panel">
          <h2>Today's sessions</h2>
          {today.sessions.length > 0 ? (
            <SessionList sessions={today.sessions} timeZone={timeZone} openLabel="now" />
          ) : (
            <p className="muted">Your check-in and check-out times will appear here.</p>
          )}
        </section>
      </div>

      <div className="section-head">
        <h2>{formatMonth(data.month)}</h2>
        <Link to="/history">View calendar</Link>
      </div>
      <MonthSummary summary={summary} />
    </>
  );
};

export default Today;
