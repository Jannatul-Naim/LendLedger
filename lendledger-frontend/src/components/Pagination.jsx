// Bootstrap pagination for our PageResponse { page, totalPages, first, last, totalElements }.
// "page" is zero-based (like Spring), but we show page numbers starting at 1.
export default function Pagination({ pageData, onPageChange }) {
  if (!pageData || pageData.totalPages <= 1) return null;

  const { page, totalPages, first, last } = pageData;

  // show at most 5 page numbers around the current page
  const start = Math.max(0, Math.min(page - 2, totalPages - 5));
  const pages = [];
  for (let i = start; i < Math.min(totalPages, start + 5); i++) pages.push(i);

  return (
    <nav aria-label="Pages">
      <ul className="pagination pagination-sm justify-content-center mb-0 flex-wrap">
        <li className={`page-item ${first ? 'disabled' : ''}`}>
          <button type="button" className="page-link" onClick={() => onPageChange(page - 1)}>
            &laquo;
          </button>
        </li>
        {pages.map((p) => (
          <li key={p} className={`page-item ${p === page ? 'active' : ''}`}>
            <button type="button" className="page-link" onClick={() => onPageChange(p)}>
              {p + 1}
            </button>
          </li>
        ))}
        <li className={`page-item ${last ? 'disabled' : ''}`}>
          <button type="button" className="page-link" onClick={() => onPageChange(page + 1)}>
            &raquo;
          </button>
        </li>
      </ul>
    </nav>
  );
}
