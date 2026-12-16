import { useState } from "react";
import useApi from "../hooks/useApi";
import { DAY_STATUS } from "../utils/dayStatus";
import { formatLongDate, formatMinutes, formatMonth, shiftMonth } from "../utils/format";
import LoadState from "./LoadState";
import MonthNav from "./MonthNav";
import MonthSummary from "./MonthSummary";
import SessionList from "./SessionList";
import StatusBadge from "./StatusBadge";

const WEEKDAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];

/**
 * One employee's month. `renderHeader` gets the loaded data, or null before it arrives;
 * `renderDayAction` gets the selected day and today's date.
 */
const MonthAttendance = ({ endpoint, renderHeader, renderDayAction }) => {
  const [month, setMonth] = useState(null);
  const [selectedDate, setSelectedDate] = useState(null);
  const { data, error, loading, reload } = useApi(month ? `${endpoint}?month=${month}` : endpoint);

  if (!data) {
    return (
      <>
        {renderHeader(null)}
        <LoadState error={error} onRetry={reload} />
      </>
    );
  }

  const daysByDate = new Map(data.days.map((day) => [day.date, day]));
  const [year, monthNumber] = data.month.split("-").map(Number);
  const leadingBlanks = (new Date(Date.UTC(year, monthNumber - 1, 1)).getUTCDay() + 6) % 7;
  const dayCount = new Date(Date.UTC(year, monthNumber, 0)).getUTCDate();
  // Approved leave can lie ahead, so later months can have days to show
  const lastMonth = shiftMonth(data.today.slice(0, 7), 12);
  const selected = daysByDate.get(selectedDate) ?? daysByDate.get(data.today) ?? data.days.at(-1);

  const goTo = (next) => {
    setMonth(next);
    setSelectedDate(null);
  };

  return (
    <>
      {renderHeader(data)}
      {error && <LoadState error={error} onRetry={reload} />}

      <MonthNav month={data.month} lastMonth={lastMonth} loading={loading} onChange={goTo} />

      <MonthSummary summary={data.summary} />

      <div className="month-layout">
        <div className="calendar">
          {WEEKDAYS.map((name) => <div key={name} className="weekday">{name}</div>)}
          {Array.from({ length: dayCount }, (_, index) => {
            const date = `${data.month}-${String(index + 1).padStart(2, "0")}`;
            const day = daysByDate.get(date);
            const style = index === 0 ? { gridColumnStart: leadingBlanks + 1 } : undefined;
            const todayClass = date === data.today ? " is-today" : "";
            if (!day) {
              return <div key={date} className={`day${todayClass}`} style={style}><span className="day-number">{index + 1}</span></div>;
            }
            const { label, tone } = DAY_STATUS[day.status];
            return (
              <button
                key={date}
                type="button"
                className={`day tone-${tone}${todayClass}`}
                style={style}
                aria-pressed={day === selected}
                aria-label={`${formatLongDate(date)}: ${label}`}
                onClick={() => setSelectedDate(date)}
              >
                <span className="day-number">{index + 1}</span>
                <span className="day-label">{label}</span>
                {day.workedMinutes > 0 && <span className="day-hours">{formatMinutes(day.workedMinutes)}</span>}
              </button>
            );
          })}
        </div>

        <section className="panel day-detail" aria-live="polite">
          {selected ? (
            <>
              <h3>{formatLongDate(selected.date)}</h3>
              <StatusBadge status={selected.status} />
              {selected.sessions.length > 0 ? (
                <>
                  <SessionList
                    sessions={selected.sessions}
                    timeZone={data.timeZone}
                    openLabel={selected.status === "WORKING" ? "now" : "no check-out"}
                  />
                  <p className="total"><span>Recorded hours</span><strong>{formatMinutes(selected.workedMinutes)}</strong></p>
                  {selected.status === "MISSED_CHECKOUT" && (
                    <p className="muted">The open session isn't counted, because its end time is unknown.</p>
                  )}
                </>
              ) : (
                <p className="muted">{selected.status === "ON_LEAVE" ? "Approved leave." : "No check-in recorded."}</p>
              )}
              {renderDayAction?.(selected, data.today)}
            </>
          ) : (
            <p className="muted">No attendance in {formatMonth(data.month)}.</p>
          )}
        </section>
      </div>
    </>
  );
};

export default MonthAttendance;
