import { formatDate, formatTime } from "../utils/format";
import { LEAVE_TYPES, REQUEST_STATUS, countDays } from "../utils/requests";

const formatSessions = (sessions, timeZone) =>
  sessions.length
    ? sessions
        .map(({ checkIn, checkOut }) => `${formatTime(checkIn, timeZone)} to ${checkOut ? formatTime(checkOut, timeZone) : "no check-out"}`)
        .join(", ")
    : "No check-in";

/** One leave or correction request. `children` are its buttons. */
const RequestItem = ({ request, timeZone, showPerson, children }) => {
  const isLeave = Boolean(request.type);
  const { label, tone } = REQUEST_STATUS[request.status];

  return (
    <li className="request">
      <div className="request-body">
        <div className="request-title">
          <h3>
            {showPerson && <>{request.name}: </>}
            {isLeave ? `${LEAVE_TYPES[request.type]}, ${countDays(request.days)}` : `Correct ${formatDate(request.date)}`}
          </h3>
          {request.status !== "PENDING" && <span className={`badge tone-${tone}`}>{label}</span>}
        </div>
        {isLeave ? (
          <p>{request.from === request.to ? formatDate(request.from) : `${formatDate(request.from)} to ${formatDate(request.to)}`}</p>
        ) : (
          <dl className="compare">
            {request.recordedSessions && <div><dt>Recorded</dt><dd>{formatSessions(request.recordedSessions, timeZone)}</dd></div>}
            <div><dt>Requested</dt><dd>{formatSessions(request.requestedSessions, timeZone)}</dd></div>
          </dl>
        )}
        <p className="muted">Reason: {request.reason}</p>
        {request.decidedBy && request.status !== "CANCELLED" && (
          <p className="muted">
            {label} by {request.decidedBy}{request.decisionNote && `: ${request.decisionNote}`}
          </p>
        )}
      </div>
      {children && <div className="request-actions">{children}</div>}
    </li>
  );
};

export default RequestItem;
