import { formatMinutes, formatTime } from "../utils/format";

const SessionList = ({ sessions, timeZone, openLabel }) => (
  <ol className="sessions">
    {sessions.map((session) => (
      <li key={session.checkIn}>
        <span>
          {formatTime(session.checkIn, timeZone)} to{" "}
          {session.checkOut ? formatTime(session.checkOut, timeZone) : openLabel}
        </span>
        {session.checkOut && <span className="muted">{formatMinutes(session.minutes)}</span>}
      </li>
    ))}
  </ol>
);

export default SessionList;
