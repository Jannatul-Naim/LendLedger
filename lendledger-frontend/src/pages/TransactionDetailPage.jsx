// One record: all details, plus Edit and Delete while it is still editable
// (PENDING_CONFIRMATION or ACTIVE - the backend enforces the same rule).
import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { deleteTransaction, getTransaction, updateTransaction } from '../api/transactionApi';
import ErrorAlert from '../components/ErrorAlert';
import Loading from '../components/Loading';
import StatusBadge from '../components/StatusBadge';
import { DIRECTIONS, ITEM_CONDITIONS } from '../utils/constants';
import { fileUrl, formatDate, formatMoney, getErrorMessage, getFieldErrors, todayISO } from '../utils/format';

/** Build the edit form's starting values from a record. */
function toForm(tx) {
  return {
    direction: tx.direction,
    transactionDate: tx.transactionDate,
    dueDate: tx.dueDate || '',
    note: tx.note || '',
    amount: tx.money?.amount ?? '',
    itemName: tx.item?.itemName || '',
    description: tx.item?.description || '',
    conditionGiven: tx.item?.conditionGiven || 'GOOD',
  };
}

function Row({ label, children }) {
  return (
    <div className="row py-2 border-bottom">
      <div className="col-5 col-md-4 text-muted small">{label}</div>
      <div className="col-7 col-md-8 text-break">{children}</div>
    </div>
  );
}

export default function TransactionDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [tx, setTx] = useState(null);
  const [error, setError] = useState('');
  const [editing, setEditing] = useState(false);
  const [form, setForm] = useState(null);
  const [fieldErrors, setFieldErrors] = useState({});
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    getTransaction(id)
      .then(setTx)
      .catch((err) => setError(getErrorMessage(err)));
  }, [id]);

  if (!tx) return error ? <ErrorAlert message={error} /> : <Loading />;

  const isMoney = tx.type === 'MONEY';
  const direction = DIRECTIONS[tx.direction];

  const startEdit = () => {
    setForm(toForm(tx));
    setFieldErrors({});
    setError('');
    setEditing(true);
  };

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setFieldErrors({});
    try {
      const body = { ...form, dueDate: form.dueDate || null, amount: isMoney ? form.amount || null : null };
      setTx(await updateTransaction(tx.id, body));
      setEditing(false);
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!window.confirm('Delete this record? This cannot be undone.')) return;
    try {
      await deleteTransaction(tx.id);
      navigate('/transactions');
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const invalid = (name) => (fieldErrors[name] ? 'is-invalid' : '');

  return (
    <div className="mx-auto" style={{ maxWidth: 760 }}>
      <Link to="/transactions" className="small text-decoration-none">
        <i className="bi bi-arrow-left" /> Transactions
      </Link>

      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 my-3">
        <div>
          <div className="small text-muted">
            <i className={`bi ${isMoney ? 'bi-cash-coin' : 'bi-box-seam'} me-1`} />
            {isMoney ? 'Money' : 'Item'} · {direction.verb}
          </div>
          <h1 className="h3 mb-0">{tx.displayValue}</h1>
        </div>
        <StatusBadge status={tx.status} />
      </div>

      <ErrorAlert message={error} onClose={() => setError('')} />

      {tx.pastDue && (
        <div className="alert alert-warning">
          <i className="bi bi-alarm me-2" />The due date ({formatDate(tx.dueDate)}) has passed.
        </div>
      )}

      {!editing ? (
        /* ------------------------- VIEW MODE ------------------------- */
        <div className="card shadow-sm border-0">
          <div className="card-body">
            {tx.item?.photoUrl && (
              <div className="text-center mb-3">
                <img src={fileUrl(tx.item.photoUrl)} alt={tx.item.itemName} className="img-fluid rounded item-photo" />
              </div>
            )}
            <Row label="Contact">
              <Link to={`/contacts/${tx.contactId}`}>{tx.contactName}</Link>
            </Row>
            <Row label="Direction">
              <span className={`text-${direction.color}`}>
                <i className={`bi ${direction.icon} me-1`} />{direction.verb}
              </span>
            </Row>
            {isMoney && (
              <>
                <Row label="Amount">{formatMoney(tx.money.amount)}</Row>
                <Row label="Paid back">{formatMoney(tx.money.paidAmount)}</Row>
                <Row label="Remaining"><strong>{formatMoney(tx.money.remainingAmount)}</strong></Row>
              </>
            )}
            {!isMoney && (
              <>
                <Row label="Item">{tx.item.itemName}</Row>
                <Row label="Description">{tx.item.description || '-'}</Row>
                <Row label="Condition when given">{tx.item.conditionGiven}</Row>
                {tx.item.returnedDate && (
                  <Row label="Returned">{formatDate(tx.item.returnedDate)} ({tx.item.conditionReturned})</Row>
                )}
              </>
            )}
            <Row label="Date">{formatDate(tx.transactionDate)}</Row>
            <Row label={isMoney ? 'Due date' : 'Expected return'}>{formatDate(tx.dueDate)}</Row>
            <Row label="Note">{tx.note || '-'}</Row>
            <Row label="Settled">{tx.settled ? 'Yes' : 'No'}</Row>
          </div>

          <div className="card-footer bg-white d-flex flex-wrap gap-2 justify-content-between align-items-center">
            {tx.editable ? (
              <>
                <span className="small text-muted">
                  {tx.status === 'PENDING_CONFIRMATION' && 'Waiting for the contact to confirm. '}
                  You can still edit or delete this record.
                </span>
                <div className="d-flex gap-2">
                  <button type="button" className="btn btn-outline-primary" onClick={startEdit}>
                    <i className="bi bi-pencil me-1" />Edit
                  </button>
                  <button type="button" className="btn btn-outline-danger" onClick={handleDelete}>
                    <i className="bi bi-trash me-1" />Delete
                  </button>
                </div>
              </>
            ) : (
              <span className="small text-muted">
                <i className="bi bi-lock me-1" />
                This record is {tx.status.toLowerCase().replace('_', ' ')} and can no longer be edited or deleted.
              </span>
            )}
          </div>
        </div>
      ) : (
        /* ------------------------- EDIT MODE ------------------------- */
        <form className="card card-body shadow-sm border-0" onSubmit={handleSave} noValidate>
          <div className="mb-3">
            <label className="form-label" htmlFor="direction">Direction</label>
            <select id="direction" name="direction" className="form-select" value={form.direction} onChange={handleChange}>
              {Object.entries(DIRECTIONS).map(([key, d]) => <option key={key} value={key}>{d.verb}</option>)}
            </select>
          </div>

          {isMoney ? (
            <div className="mb-3">
              <label className="form-label" htmlFor="amount">Amount (৳)</label>
              <input id="amount" name="amount" type="number" min="0.01" step="0.01"
                     className={`form-control ${invalid('amount')}`} value={form.amount} onChange={handleChange} />
              <div className="invalid-feedback">{fieldErrors.amount}</div>
            </div>
          ) : (
            <>
              <div className="row g-3 mb-3">
                <div className="col-sm-8">
                  <label className="form-label" htmlFor="itemName">Item name</label>
                  <input id="itemName" name="itemName" maxLength={100}
                         className={`form-control ${invalid('itemName')}`} value={form.itemName} onChange={handleChange} />
                  <div className="invalid-feedback">{fieldErrors.itemName}</div>
                </div>
                <div className="col-sm-4">
                  <label className="form-label" htmlFor="conditionGiven">Condition</label>
                  <select id="conditionGiven" name="conditionGiven" className="form-select"
                          value={form.conditionGiven} onChange={handleChange}>
                    {ITEM_CONDITIONS.map((c) => <option key={c} value={c}>{c}</option>)}
                  </select>
                </div>
              </div>
              <div className="mb-3">
                <label className="form-label" htmlFor="description">Description</label>
                <textarea id="description" name="description" rows="2" maxLength={500}
                          className="form-control" value={form.description} onChange={handleChange} />
              </div>
            </>
          )}

          <div className="row g-3 mb-3">
            <div className="col-sm-6">
              <label className="form-label" htmlFor="transactionDate">Date</label>
              <input id="transactionDate" name="transactionDate" type="date" max={todayISO()}
                     className={`form-control ${invalid('transactionDate')}`} value={form.transactionDate} onChange={handleChange} />
              <div className="invalid-feedback">{fieldErrors.transactionDate}</div>
            </div>
            <div className="col-sm-6">
              <label className="form-label" htmlFor="dueDate">{isMoney ? 'Due date' : 'Expected return date'}</label>
              <input id="dueDate" name="dueDate" type="date"
                     className={`form-control ${invalid('dueDate')}`} value={form.dueDate} onChange={handleChange} />
              <div className="invalid-feedback">{fieldErrors.dueDate}</div>
            </div>
          </div>

          <div className="mb-3">
            <label className="form-label" htmlFor="note">Note</label>
            <textarea id="note" name="note" rows="2" maxLength={500}
                      className="form-control" value={form.note} onChange={handleChange} />
          </div>

          <div className="d-flex gap-2 justify-content-end">
            <button type="button" className="btn btn-outline-secondary" onClick={() => setEditing(false)}>Cancel</button>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving && <span className="spinner-border spinner-border-sm me-2" />}
              Save changes
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
