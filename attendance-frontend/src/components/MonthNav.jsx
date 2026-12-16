import { LuChevronLeft, LuChevronRight } from "react-icons/lu";
import { formatMonth, shiftMonth } from "../utils/format";

const MonthNav = ({ month, lastMonth, loading, onChange }) => (
  <div className="month-nav">
    <button type="button" className="btn btn-icon" aria-label="Previous month" disabled={loading} onClick={() => onChange(shiftMonth(month, -1))}>
      <LuChevronLeft aria-hidden="true" />
    </button>
    <h2 aria-live="polite">{formatMonth(month)}</h2>
    <button type="button" className="btn btn-icon" aria-label="Next month" disabled={loading || month >= lastMonth} onClick={() => onChange(shiftMonth(month, 1))}>
      <LuChevronRight aria-hidden="true" />
    </button>
  </div>
);

export default MonthNav;
