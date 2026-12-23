import { formatMinutes } from "../utils/format";

const MonthSummary = ({ summary }) => (
  <dl className="stats">
    <div><dt>Present</dt><dd>{summary.present}</dd></div>
    <div><dt>Half days</dt><dd>{summary.halfDay}</dd></div>
    <div><dt>Absent</dt><dd>{summary.absent}</dd></div>
    <div><dt>On leave</dt><dd>{summary.onLeave}</dd></div>
    <div><dt>Missed check-outs</dt><dd>{summary.missedCheckout}</dd></div>
    <div><dt>Total hours</dt><dd>{formatMinutes(summary.totalMinutes)}</dd></div>
    <div><dt>Average per day</dt><dd>{formatMinutes(summary.averageMinutes)}</dd></div>
  </dl>
);

export default MonthSummary;
