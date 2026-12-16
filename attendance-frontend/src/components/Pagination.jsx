const Pagination = ({ page, totalPages, loading, onChange }) =>
  totalPages > 1 && (
    <div className="pagination">
      <button type="button" className="btn" disabled={loading || page === 0} onClick={() => onChange(page - 1)}>Previous</button>
      <span>Page {page + 1} of {totalPages}</span>
      <button type="button" className="btn" disabled={loading || page + 1 >= totalPages} onClick={() => onChange(page + 1)}>Next</button>
    </div>
  );

export default Pagination;
