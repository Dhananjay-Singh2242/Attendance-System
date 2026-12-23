import { useCallback } from "react";
import { Link, useSearchParams } from "react-router-dom";
import DownloadButton from "../../components/DownloadButton";
import LoadState from "../../components/LoadState";
import Pagination from "../../components/Pagination";
import SearchField from "../../components/SearchField";
import StatusBadge from "../../components/StatusBadge";
import useApi from "../../hooks/useApi";
import { DAY_STATUS } from "../../utils/dayStatus";
import { formatDate, formatMinutes, formatTime, localToday, shiftDate } from "../../utils/format";

const AdminAttendance = () => {
  // Filters live in the URL, so a filtered view survives a refresh and the back button
  const [params, setParams] = useSearchParams();
  const today = localToday();
  const from = params.get("from") || today;
  const to = params.get("to") || today;
  const status = params.get("status") || "";
  const search = params.get("q") || "";
  const page = Number(params.get("page")) || 0;

  const update = useCallback(
    (changes) =>
      setParams((current) => {
        const next = new URLSearchParams(current);
        next.delete("page");
        Object.entries(changes).forEach(([key, value]) => (value ? next.set(key, value) : next.delete(key)));
        return next;
      }, { replace: true }),
    [setParams]
  );
  const onSearch = useCallback((q) => update({ q }), [update]);

  const query = new URLSearchParams({ from, to });
  if (status) query.set("status", status);
  if (search) query.set("query", search);
  const { data, error, loading, reload } = useApi(`/api/admin/attendance?${query}&page=${page}&size=20`);

  const yesterday = shiftDate(today, -1);
  const presets = [
    { label: "Today", from: today, to: today },
    { label: "Yesterday", from: yesterday, to: yesterday },
    { label: "Last 7 days", from: shiftDate(today, -6), to: today },
    { label: "This month", from: `${today.slice(0, 7)}-01`, to: today },
  ];

  return (
    <>
      <div className="page-head">
        <h1>Attendance</h1>
        <DownloadButton
          url={`/api/admin/attendance/export?${query}`}
          fileName={from === to ? `attendance-${from}.csv` : `attendance-${from}-to-${to}.csv`}
          disabled={!data?.totalElements}
        />
      </div>

      <div className="presets" role="group" aria-label="Date range">
        {presets.map((preset) => (
          <button
            key={preset.label}
            type="button"
            className="chip"
            aria-pressed={preset.from === from && preset.to === to}
            onClick={() => update({ from: preset.from, to: preset.to })}
          >
            {preset.label}
          </button>
        ))}
      </div>

      <div className="filters">
        <label>
          From
          <input type="date" value={from} max={today}
            onChange={(e) => e.target.value && update({ from: e.target.value, to: e.target.value > to ? e.target.value : to })} />
        </label>
        <label>
          To
          <input type="date" value={to} min={from} max={today} onChange={(e) => e.target.value && update({ from, to: e.target.value })} />
        </label>
        <label>
          Status
          <select value={status} onChange={(e) => update({ status: e.target.value })}>
            <option value="">All</option>
            {Object.entries(DAY_STATUS).map(([key, { label }]) => <option key={key} value={key}>{label}</option>)}
          </select>
        </label>
        <SearchField value={search} onSearch={onSearch} label="Search name or email" />
      </div>

      {(error || !data) && <LoadState error={error} onRetry={reload} />}
      {data && !error && (
        <>
          <p className="muted result-count" role="status">
            {data.totalElements} {data.totalElements === 1 ? "record" : "records"}
          </p>
          <div className="table-wrap" aria-busy={loading}>
            <table>
              <thead>
                <tr><th>Employee</th><th>Date</th><th>Status</th><th>First in</th><th>Last out</th><th className="num">Hours</th></tr>
              </thead>
              <tbody>
                {data.content.map(({ keycloakId, userId, name, email, day }) => (
                  <tr key={`${keycloakId} ${day.date}`}>
                    <td>
                      {userId ? <Link to={`/admin/employees/${userId}`}>{name}</Link> : name}
                      <span className="cell-sub">{userId ? email : "Account deleted"}</span>
                    </td>
                    <td>{formatDate(day.date)}</td>
                    <td><StatusBadge status={day.status} /></td>
                    <td>{formatTime(day.firstCheckIn, data.timeZone)}</td>
                    <td>{formatTime(day.lastCheckOut, data.timeZone)}</td>
                    <td className="num">{day.sessions.length ? formatMinutes(day.workedMinutes) : "–"}</td>
                  </tr>
                ))}
                {data.content.length === 0 && (
                  <tr><td colSpan="6" className="empty">No records match these filters.</td></tr>
                )}
              </tbody>
            </table>
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} loading={loading} onChange={(next) => update({ page: String(next) })} />
        </>
      )}
    </>
  );
};

export default AdminAttendance;
