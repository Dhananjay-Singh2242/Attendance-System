import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import LoadState from "../../components/LoadState";
import StatusBadge from "../../components/StatusBadge";
import useApi from "../../hooks/useApi";
import { formatLongDate, formatTime } from "../../utils/format";

const AdminOverview = () => {
  const { data, error, reload } = useApi("/api/admin/overview");
  const [filter, setFilter] = useState(null);

  useEffect(() => {
    const timer = setInterval(reload, 60_000);
    return () => clearInterval(timer);
  }, [reload]);

  if (!data) return <LoadState error={error} onRetry={reload} />;

  const tiles = [
    { status: null, label: "Employees", value: data.employees },
    { status: "WORKING", label: "Working now", value: data.working },
    { status: "CHECKED_OUT", label: "Checked out", value: data.checkedOut },
    { status: "NOT_IN", label: "Not in yet", value: data.notIn },
    { status: "ON_LEAVE", label: "On leave", value: data.onLeave },
  ];
  const people = filter ? data.people.filter((person) => person.day.status === filter) : data.people;

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Overview</h1>
          <p className="muted">{formatLongDate(data.date)}{!data.workingDay && ", a day off"}</p>
        </div>
      </div>
      {error && <LoadState error={error} onRetry={reload} />}

      <div className="tiles" role="group" aria-label="Filter employees by status">
        {tiles.map(({ status, label, value }) => (
          <button key={label} type="button" className="tile" aria-pressed={filter === status} onClick={() => setFilter(status)}>
            <span className="tile-value">{value}</span>
            <span>{label}</span>
          </button>
        ))}
      </div>

      <div className="table-wrap">
        <table>
          <thead>
            <tr><th>Employee</th><th>Status</th><th>First in</th><th>Last out</th></tr>
          </thead>
          <tbody>
            {people.map(({ userId, name, email, day }) => (
              <tr key={userId}>
                <td>
                  <Link to={`/admin/employees/${userId}`}>{name}</Link>
                  <span className="cell-sub">{email}</span>
                </td>
                <td><StatusBadge status={day.status} /></td>
                <td>{formatTime(day.firstCheckIn, data.timeZone)}</td>
                <td>{formatTime(day.lastCheckOut, data.timeZone)}</td>
              </tr>
            ))}
            {people.length === 0 && (
              <tr><td colSpan="4" className="empty">{filter ? "Nobody has this status right now." : "No employees yet. Add them on the Employees page."}</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </>
  );
};

export default AdminOverview;
