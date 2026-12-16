import { useState } from "react";
import api from "../api/apiClient";
import { LEAVE_TYPES, countDays } from "../utils/requests";
import FormDialog from "./FormDialog";

const LeaveDialog = ({ data, onClose, onDone }) => {
  const [from, setFrom] = useState(data.today);
  const [to, setTo] = useState(data.today);

  return (
    <FormDialog
      title="Apply for leave"
      submitLabel="Send request"
      onClose={onClose}
      onSubmit={async (values) => {
        await api.post("/api/requests/leave", values);
        onDone();
      }}
    >
      <label>
        Leave type
        <select name="type">
          {data.balances.map(({ type, remaining }) => (
            <option key={type} value={type}>
              {LEAVE_TYPES[type]}{remaining !== null && ` (${countDays(remaining)} left this year)`}
            </option>
          ))}
        </select>
      </label>
      <div className="field-row">
        <label>
          First day
          <input type="date" name="from" required min={data.earliestDate} value={from}
            onChange={(e) => { setFrom(e.target.value); if (e.target.value > to) setTo(e.target.value); }} />
        </label>
        <label>
          Last day
          <input type="date" name="to" required min={from} value={to} onChange={(e) => setTo(e.target.value)} />
        </label>
      </div>
      <p className="hint">Only working days are taken from your balance.</p>
      <label>Reason<textarea name="reason" required maxLength={500} rows={3} /></label>
    </FormDialog>
  );
};

export default LeaveDialog;
