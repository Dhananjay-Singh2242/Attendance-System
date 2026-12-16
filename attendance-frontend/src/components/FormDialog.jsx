import { useState } from "react";
import { getErrorMessage } from "../utils/apiError";
import Dialog from "./Dialog";

/** A dialog form that stays open with the error when saving fails. onSubmit gets the named fields. */
const FormDialog = ({ title, submitLabel, danger, onSubmit, onClose, children }) => {
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);

  const submit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await onSubmit(Object.fromEntries(new FormData(e.currentTarget)));
    } catch (err) {
      setError(getErrorMessage(err, "That didn't work. Try again."));
      setSaving(false);
    }
  };

  return (
    <Dialog title={title} onClose={onClose}>
      <form onSubmit={submit}>
        {children}
        {error && <p className="field-error" role="alert">{error}</p>}
        <div className="dialog-actions">
          <button type="button" className="btn" onClick={onClose}>Cancel</button>
          <button className={`btn ${danger ? "btn-danger" : "btn-primary"}`} disabled={saving}>{submitLabel}</button>
        </div>
      </form>
    </Dialog>
  );
};

export default FormDialog;
