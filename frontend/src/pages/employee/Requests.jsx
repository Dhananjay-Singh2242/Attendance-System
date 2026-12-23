import { useState } from "react";
import { useSearchParams } from "react-router-dom";
import api from "../../api/apiClient";
import CorrectionDialog from "../../components/CorrectionDialog";
import FormDialog from "../../components/FormDialog";
import LeaveDialog from "../../components/LeaveDialog";
import LoadState from "../../components/LoadState";
import RequestItem from "../../components/RequestItem";
import useApi from "../../hooks/useApi";
import { LEAVE_TYPES, countDays } from "../../utils/requests";

const Requests = () => {
  const { data, error, reload } = useApi("/api/requests/me");
  // ?correct=<date> opens the correction form, so other pages can link to it
  const [params, setParams] = useSearchParams();
  const correctDate = params.get("correct");
  const [dialog, setDialog] = useState(null); // "leave" | "correction" | { cancel: request }

  if (!data) return <LoadState error={error} onRetry={reload} />;

  const close = () => {
    setDialog(null);
    if (correctDate) setParams({}, { replace: true });
  };
  const done = () => {
    close();
    reload();
  };
  const list = (requests, empty) =>
    requests.length ? (
      <ul className="requests">
        {requests.map((request) => (
          <RequestItem key={request.id} request={request} timeZone={data.timeZone}>
            {request.cancellable && (
              <button type="button" className="btn" onClick={() => setDialog({ cancel: request })}>
                {request.type ? "Cancel leave" : "Cancel request"}
              </button>
            )}
          </RequestItem>
        ))}
      </ul>
    ) : (
      <p className="muted">{empty}</p>
    );

  return (
    <>
      <div className="page-head">
        <h1>My requests</h1>
        <div className="head-actions">
          <button type="button" className="btn" onClick={() => setDialog("correction")}>Request a correction</button>
          <button type="button" className="btn btn-primary" onClick={() => setDialog("leave")}>Apply for leave</button>
        </div>
      </div>
      {error && <LoadState error={error} onRetry={reload} />}

      <h2 className="block-title">Leave balance for {data.today.slice(0, 4)}</h2>
      <dl className="stats">
        {data.balances.map(({ type, allowance, approved, pending, remaining }) => (
          <div key={type}>
            <dt>{LEAVE_TYPES[type]}</dt>
            <dd>{allowance === null ? `${countDays(approved)} taken` : `${countDays(remaining)} left`}</dd>
            <dd className="stat-note">
              {allowance !== null && `${approved} of ${allowance} approved`}
              {allowance !== null && pending > 0 && ", "}
              {pending > 0 && `${pending} waiting`}
            </dd>
          </div>
        ))}
      </dl>

      <h2 className="block-title">Leave</h2>
      {list(data.leaves, "You haven't applied for leave yet.")}
      <h2 className="block-title">Attendance corrections</h2>
      {list(data.corrections, "No corrections. If you forget to check in or out, request a correction here.")}

      {dialog === "leave" && <LeaveDialog data={data} onClose={close} onDone={done} />}
      {(dialog === "correction" || (correctDate && !dialog)) && (
        <CorrectionDialog data={data} initialDate={correctDate} onClose={close} onDone={done} />
      )}
      {dialog?.cancel && (
        <FormDialog
          title={dialog.cancel.type ? "Cancel this leave?" : "Cancel this request?"}
          submitLabel={dialog.cancel.type ? "Yes, cancel leave" : "Yes, cancel request"}
          danger
          onClose={close}
          onSubmit={async () => {
            await api.post(`/api/requests/${dialog.cancel.type ? "leave" : "corrections"}/${dialog.cancel.id}/cancel`);
            done();
          }}
        >
          <p>{dialog.cancel.type ? "The days go back to your balance." : "Your attendance stays as it is."}</p>
        </FormDialog>
      )}
    </>
  );
};

export default Requests;
