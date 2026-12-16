/** What to show before a page has data: an error with a retry, or a loading line */
const LoadState = ({ error, onRetry }) =>
  error ? (
    <div className="notice notice-error" role="alert">
      <span>{error}</span>
      <button type="button" className="btn btn-quiet" onClick={onRetry}>Try again</button>
    </div>
  ) : (
    <p className="muted" role="status">Loading…</p>
  );

export default LoadState;
