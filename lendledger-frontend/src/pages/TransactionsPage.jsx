// All records with tabs (Lent / Borrowed), filters, sorting and pagination.
// Filters are kept in the URL (?direction=LEND&status=ACTIVE&page=0 ...), so the browser's
// Back button and shared links keep the same view.
//
// Update 3: "Excel" downloads the records that match the current filters (Apache POI on the server).
//
// Update 2: the same page also shows "Shared with me" (<TransactionsPage shared />):
// records other people created with me as their linked contact. The tabs still mean
// "I lent" / "I borrowed" - the backend flips the direction for me.
import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { getSharedTransactions, getTransactions } from '../api/transactionApi';
import { downloadTransactionsReport } from '../api/reportApi';
import ContactSelect from '../components/ContactSelect';
import ErrorAlert from '../components/ErrorAlert';
import Loading from '../components/Loading';
import Pagination from '../components/Pagination';
import TransactionList from '../components/TransactionList';
import { DIRECTIONS, PAGE_SIZES, SORT_OPTIONS, STATUSES } from '../utils/constants';
import { getErrorMessage } from '../utils/format';

const DEFAULTS = {
  direction: 'LEND',
  type: '',
  status: '',
  contactId: '',
  from: '',
  to: '',
  q: '',
  sort: 'transactionDate,desc',
  size: '10',
  page: '0',
};

export default function TransactionsPage({ shared = false }) {
  const [searchParams, setSearchParams] = useSearchParams();
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [showFilters, setShowFilters] = useState(false);
  const [exporting, setExporting] = useState(false);

  // current filter values = defaults overwritten by whatever is in the URL
  const filters = { ...DEFAULTS, ...Object.fromEntries(searchParams.entries()) };
  const queryKey = searchParams.toString();

  useEffect(() => {
    setLoading(true);
    setError('');
    const load = shared ? getSharedTransactions : getTransactions;
    load({ ...filters, page: Number(filters.page), size: Number(filters.size) })
      .then(setData)
      .catch((err) => setError(getErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [queryKey, shared]); // re-run only when the URL query (or the page mode) changes

  /** Change one or more filters. Any filter change jumps back to the first page. */
  const updateFilters = (changes, resetPage = true) => {
    const next = { ...filters, ...changes };
    if (resetPage) next.page = '0';
    // keep the URL short: only store values that differ from the defaults
    const params = Object.fromEntries(
      Object.entries(next).filter(([key, value]) => value !== '' && String(value) !== DEFAULTS[key])
    );
    setSearchParams(params);
  };

  const handleInput = (e) => updateFilters({ [e.target.name]: e.target.value });

  const clearFilters = () => updateFilters({ ...DEFAULTS, direction: filters.direction });

  /** Excel of the records matching the filters (without the tab's direction: both sides are useful in a report). */
  const exportExcel = async () => {
    setExporting(true);
    setError('');
    try {
      const { type, status, contactId, from, to, q } = filters;
      // "Transactions" = my own records + shared ones; "Shared with me" = the same report
      await downloadTransactionsReport({ type, status, contactId: shared ? '' : contactId, from, to, q });
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setExporting(false);
    }
  };

  const activeFilterCount = ['type', 'status', 'contactId', 'from', 'to', 'q'].filter((k) => filters[k]).length;

  const emptyText = shared
    ? `Nobody has shared a record where you ${filters.direction === 'LEND' ? 'lent' : 'borrowed'} with these filters.`
    : `No ${DIRECTIONS[filters.direction]?.label.toLowerCase() || ''} records match these filters.`;

  return (
    <>
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
          <h1 className="h3 mb-0">{shared ? 'Shared with me' : 'Transactions'}</h1>
          {shared && (
            <div className="small text-muted">
              Records your contacts created about you. Confirm the pending ones so both of you see the same numbers.
            </div>
          )}
        </div>
        {!shared && (
          <div className="d-flex gap-2">
            <Link to="/transactions/new/money" className="btn btn-success">
              <i className="bi bi-plus-lg me-1" />Money
            </Link>
            <Link to="/transactions/new/item" className="btn btn-warning">
              <i className="bi bi-plus-lg me-1" />Item
            </Link>
          </div>
        )}
      </div>

      {/* ---------- Tabs: Lent / Borrowed ---------- */}
      <ul className="nav nav-tabs mb-3">
        {Object.entries(DIRECTIONS).map(([key, info]) => (
          <li className="nav-item" key={key}>
            <button
              type="button"
              className={`nav-link ${filters.direction === key ? 'active fw-semibold' : ''}`}
              onClick={() => updateFilters({ direction: key })}
            >
              <i className={`bi ${info.icon} text-${info.color} me-1`} />
              {shared ? info.verb : info.label}
            </button>
          </li>
        ))}
      </ul>

      {/* ---------- Search + filter toggle ---------- */}
      <div className="d-flex flex-wrap gap-2 mb-2">
        <div className="input-group flex-grow-1" style={{ maxWidth: 420 }}>
          <span className="input-group-text"><i className="bi bi-search" /></span>
          <input
            type="search"
            name="q"
            key={filters.q /* re-create the input when the filter is cleared */}
            className="form-control"
            placeholder={shared ? 'Search note, person or item' : 'Search note, contact or item'}
            defaultValue={filters.q}
            onKeyDown={(e) => e.key === 'Enter' && updateFilters({ q: e.target.value.trim() })}
            onBlur={(e) => e.target.value.trim() !== filters.q && updateFilters({ q: e.target.value.trim() })}
          />
        </div>
        <select name="sort" className="form-select w-auto" value={filters.sort} onChange={handleInput} aria-label="Sort">
          {SORT_OPTIONS.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
        </select>
        <button type="button" className="btn btn-outline-secondary" onClick={() => setShowFilters(!showFilters)}>
          <i className="bi bi-funnel me-1" />
          Filters {activeFilterCount > 0 && <span className="badge text-bg-primary">{activeFilterCount}</span>}
        </button>
        <button type="button" className="btn btn-outline-success" onClick={exportExcel} disabled={exporting}
          title="Download the records that match these filters as an Excel file">
          {exporting ? <span className="spinner-border spinner-border-sm me-1" /> : <i className="bi bi-file-earmark-excel me-1" />}
          Excel
        </button>
      </div>

      {/* ---------- Filter panel ---------- */}
      {showFilters && (
        <div className="card card-body shadow-sm border-0 mb-3">
          <div className="row g-2">
            <div className="col-6 col-md-4 col-lg-2">
              <label className="form-label small" htmlFor="f-type">Type</label>
              <select id="f-type" name="type" className="form-select form-select-sm" value={filters.type} onChange={handleInput}>
                <option value="">All</option>
                <option value="MONEY">Money</option>
                <option value="ITEM">Item</option>
              </select>
            </div>
            <div className="col-6 col-md-4 col-lg-3">
              <label className="form-label small" htmlFor="f-status">Status</label>
              <select id="f-status" name="status" className="form-select form-select-sm" value={filters.status} onChange={handleInput}>
                <option value="">All</option>
                {Object.entries(STATUSES).map(([key, s]) => <option key={key} value={key}>{s.label}</option>)}
              </select>
            </div>
            {!shared && (
              <div className="col-12 col-md-4 col-lg-3">
                <label className="form-label small" htmlFor="f-contact">Contact</label>
                <ContactSelect id="f-contact" name="contactId" value={filters.contactId} onChange={handleInput} placeholder="All contacts" />
              </div>
            )}
            <div className="col-6 col-md-4 col-lg-2">
              <label className="form-label small" htmlFor="f-from">From</label>
              <input id="f-from" type="date" name="from" className="form-control form-control-sm" value={filters.from} onChange={handleInput} />
            </div>
            <div className="col-6 col-md-4 col-lg-2">
              <label className="form-label small" htmlFor="f-to">To</label>
              <input id="f-to" type="date" name="to" className="form-control form-control-sm" value={filters.to} onChange={handleInput} />
            </div>
          </div>
          <div className="mt-2">
            <button type="button" className="btn btn-sm btn-link px-0" onClick={clearFilters}>Clear filters</button>
          </div>
        </div>
      )}

      <ErrorAlert message={error} />

      {/* ---------- Results ---------- */}
      <div className="card shadow-sm border-0">
        {loading && !data ? (
          <Loading />
        ) : (
          <div style={{ opacity: loading ? 0.5 : 1 }}>
            <TransactionList
              transactions={data?.content}
              emptyText={emptyText}
            />
          </div>
        )}
        {data && data.totalElements > 0 && (
          <div className="card-footer bg-white d-flex flex-wrap justify-content-between align-items-center gap-2">
            <span className="small text-muted">
              {data.totalElements} record{data.totalElements === 1 ? '' : 's'}
            </span>
            <Pagination pageData={data} onPageChange={(p) => updateFilters({ page: String(p) }, false)} />
            <select name="size" className="form-select form-select-sm w-auto" value={filters.size} onChange={handleInput} aria-label="Page size">
              {PAGE_SIZES.map((s) => <option key={s} value={s}>{s} / page</option>)}
            </select>
          </div>
        )}
      </div>
    </>
  );
}
