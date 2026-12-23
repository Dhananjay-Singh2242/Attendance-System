import { Link } from "react-router-dom";
import MonthAttendance from "../../components/MonthAttendance";
import { shiftDate } from "../../utils/format";

const History = () => (
  <MonthAttendance
    endpoint="/api/attendance/me"
    renderHeader={() => <div className="page-head"><h1>My attendance</h1></div>}
    renderDayAction={(day, today) =>
      // The backend accepts corrections for the last 31 days
      day.date < today && day.date >= shiftDate(today, -31) && (
        <Link className="btn day-action" to={`/requests?correct=${day.date}`}>Request a correction</Link>
      )
    }
  />
);

export default History;
