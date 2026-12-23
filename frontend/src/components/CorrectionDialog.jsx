import { useState } from "react";
import { LuPlus, LuTrash2 } from "react-icons/lu";
import api from "../api/apiClient";
import useApi from "../hooks/useApi";
import { shiftDate, toTimeInput } from "../utils/format";
import FormDialog from "./FormDialog";
import LoadState from "./LoadState";

// Accidental in-and-out within a minute can't be expressed in hours and minutes, so it is left out
const toRows = (day, timeZone) => {
  const rows = (day?.sessions ?? [])
    .map(({ checkIn, checkOut }) => ({ checkIn: toTimeInput(checkIn, timeZone), checkOut: toTimeInput(checkOut, timeZone) }))
    .filter((row) => row.checkIn !== row.checkOut);
  return rows.length ? rows : [{ checkIn: "", checkOut: "" }];
};

const SessionFields = ({ initialRows, onChange }) => {
  const [rows, setRows] = useState(() => initialRows.map((row, id) => ({ ...row, id })));
  const update = (next) => {
    setRows(next);
    onChange(next.map(({ checkIn, checkOut }) => ({ checkIn, checkOut })));
  };
  const edit = (id, change) => update(rows.map((row) => (row.id === id ? { ...row, ...change } : row)));

  return (
    <fieldset className="session-fields">
      <legend>Times you worked</legend>
      {rows.map((row, index) => (
        <div key={row.id} className="session-row">
          <input type="time" required aria-label={`Check-in ${index + 1}`} value={row.checkIn} onChange={(e) => edit(row.id, { checkIn: e.target.value })} />
          <span>to</span>
          <input type="time" required aria-label={`Check-out ${index + 1}`} value={row.checkOut} onChange={(e) => edit(row.id, { checkOut: e.target.value })} />
          {rows.length > 1 && (
            <button type="button" className="btn btn-icon" aria-label={`Remove session ${index + 1}`} onClick={() => update(rows.filter(({ id }) => id !== row.id))}>
              <LuTrash2 aria-hidden="true" />
            </button>
          )}
        </div>
      ))}
      <button type="button" className="btn btn-add" onClick={() => update([...rows, { id: Math.max(...rows.map(({ id }) => id)) + 1, checkIn: "", checkOut: "" }])}>
        <LuPlus aria-hidden="true" />
        Add session
      </button>
    </fieldset>
  );
};

const CorrectionDialog = ({ data, initialDate, onClose, onDone }) => {
  const yesterday = shiftDate(data.today, -1);
  const [date, setDate] = useState(initialDate || yesterday);
  const [edited, setEdited] = useState(null); // { date, sessions } once the user changes a time
  const month = date.slice(0, 7);
  const { data: attendance, error, reload } = useApi(`/api/attendance/me?month=${month}`);

  const loaded = attendance?.month === month;
  const recorded = loaded ? toRows(attendance.days.find((day) => day.date === date), attendance.timeZone) : null;

  return (
    <FormDialog
      title="Request a correction"
      submitLabel="Send request"
      onClose={onClose}
      onSubmit={async ({ reason }) => {
        const sessions = edited?.date === date ? edited.sessions : recorded;
        await api.post("/api/requests/corrections", { date, sessions, reason });
        onDone();
      }}
    >
      <label>
        Date
        <input type="date" required min={data.earliestDate} max={yesterday} value={date} onChange={(e) => e.target.value && setDate(e.target.value)} />
      </label>
      {recorded ? (
        <SessionFields key={date} initialRows={recorded} onChange={(sessions) => setEdited({ date, sessions })} />
      ) : (
        <LoadState error={error} onRetry={reload} />
      )}
      <label>Reason<textarea name="reason" required maxLength={500} rows={2} /></label>
    </FormDialog>
  );
};

export default CorrectionDialog;
