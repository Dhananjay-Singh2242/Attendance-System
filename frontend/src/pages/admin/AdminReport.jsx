import { Link, useSearchParams } from "react-router-dom";
import DownloadButton from "../../components/DownloadButton";
import LoadState from "../../components/LoadState";
import MonthNav from "../../components/MonthNav";
import useApi from "../../hooks/useApi";
import { formatMinutes, formatShortDate } from "../../utils/format";

const AdminReport = () => {
  const [params, setParams] = useSearchParams();
  const month = params.get("month");
  const { data, error, loading, reload } = useApi(`/api/admin/reports/monthly${month ? `?month=${encodeURIComponent(month)}` : ""}`);

  if (!data) return <LoadState error={error} onRetry={reload} />;

  const currentMonth = data.today.slice(0, 7);

  return (
    <>
      <div className="page-head">
        <h1>Monthly report</h1>
        <DownloadButton url={`/api/admin/reports/monthly/export?month=${data.month}`} fileName={`attendance-report-${data.month}.csv`} disabled={loading} />
      </div>
      {error && <LoadState error={error} onRetry={reload} />}
      <MonthNav month={data.month} lastMonth={currentMonth} loading={loading} onChange={(next) => setParams({ month: next })} />
      {data.month === currentMonth && <p className="muted result-count">Counted up to {formatShortDate(data.today)}.</p>}

      <div className="table-wrap" aria-busy={loading}>
        <table>
          <thead>
            <tr>
              <th>Employee</th>
              {["Present", "Half days", "Absent", "On leave", "Missed check-outs", "Total hours"].map((name) => <th key={name} className="num">{name}</th>)}
            </tr>
          </thead>
          <tbody>
            {data.employees.map(({ userId, name, email, summary }) => (
              <tr key={userId ?? email}>
                <td>
                  {userId ? <Link to={`/admin/employees/${userId}`}>{name}</Link> : name}
                  <span className="cell-sub">{userId ? email : "Account deleted"}</span>
                </td>
                <td className="num">{summary.present}</td>
                <td className="num">{summary.halfDay}</td>
                <td className="num">{summary.absent}</td>
                <td className="num">{summary.onLeave}</td>
                <td className="num">{summary.missedCheckout}</td>
                <td className="num">{formatMinutes(summary.totalMinutes)}</td>
              </tr>
            ))}
            {data.employees.length === 0 && <tr><td colSpan="7" className="empty">No employees yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  );
};

export default AdminReport;
