import { useState } from "react";
import { useSearchParams } from "react-router-dom";
import api from "../../api/apiClient";
import FormDialog from "../../components/FormDialog";
import LoadState from "../../components/LoadState";
import RequestItem from "../../components/RequestItem";
import useApi from "../../hooks/useApi";
import { REQUESTS_CHANGED } from "../../utils/events";

const AdminRequests = () => {
  const [params, setParams] = useSearchParams();
  const pending = params.get("show") !== "decided";
  const { data, error, loading, reload } = useApi(`/api/admin/requests?pending=${pending}`);
  const [decision, setDecision] = useState(null); // { request, approve }

  const list = (requests, empty) =>
    requests.length ? (
      <ul className="requests">
        {requests.map((request) => (
          <RequestItem key={request.id} request={request} timeZone={data.timeZone} showPerson>
            {request.status === "PENDING" && (
              <>
                <button type="button" className="btn" onClick={() => setDecision({ request, approve: false })}>Reject</button>
                <button type="button" className="btn btn-primary" onClick={() => setDecision({ request, approve: true })}>Approve</button>
              </>
            )}
          </RequestItem>
        ))}
      </ul>
    ) : (
      <p className="muted">{empty}</p>
    );

  return (
    <>
      <div className="page-head"><h1>Requests</h1></div>
      <div className="presets" role="group" aria-label="Show requests">
        <button type="button" className="chip" aria-pressed={pending} onClick={() => setParams({})}>Waiting</button>
        <button type="button" className="chip" aria-pressed={!pending} onClick={() => setParams({ show: "decided" })}>Decided</button>
      </div>

      {(error || !data) && <LoadState error={error} onRetry={reload} />}
      {data && !error && (
        <div aria-busy={loading}>
          <h2 className="block-title">Leave</h2>
          {list(data.leaves, pending ? "No leave requests waiting." : "No decided leave requests yet.")}
          <h2 className="block-title">Attendance corrections</h2>
          {list(data.corrections, pending ? "No corrections waiting." : "No decided corrections yet.")}
        </div>
      )}

      {decision && (
        <FormDialog
          title={`${decision.approve ? "Approve" : "Reject"} ${decision.request.name}'s ${decision.request.type ? "leave" : "correction"}?`}
          submitLabel={decision.approve ? "Approve" : "Reject"}
          danger={!decision.approve}
          onClose={() => setDecision(null)}
          onSubmit={async ({ note }) => {
            const kind = decision.request.type ? "leave" : "corrections";
            await api.post(`/api/admin/requests/${kind}/${decision.request.id}/decision`, { approve: decision.approve, note });
            setDecision(null);
            reload();
            window.dispatchEvent(new Event(REQUESTS_CHANGED));
          }}
        >
          {decision.approve && !decision.request.type && <p>The requested times will replace what was recorded for this day.</p>}
          <label>
            {decision.approve ? "Note (optional)" : "Reason"}
            <textarea name="note" rows={3} maxLength={500} required={!decision.approve} />
            <span className="hint">The employee will see this.</span>
          </label>
        </FormDialog>
      )}
    </>
  );
};

export default AdminRequests;
