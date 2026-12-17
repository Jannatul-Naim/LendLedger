// Edit form for a record (moved out of TransactionDetailPage in Update 2 to keep the page small).
// Only shown while the record is editable (PENDING_CONFIRMATION or ACTIVE).
import { useState } from 'react';
import { updateTransaction } from '../../api/transactionApi';
import ErrorAlert from '../ErrorAlert';
import { DIRECTIONS, ITEM_CONDITIONS } from '../../utils/constants';
import { getErrorMessage, getFieldErrors, todayISO } from '../../utils/format';

/** Build the form's starting values from a record. */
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

export default function EditTransactionForm({ tx, onSaved, onCancel }) {
  const isMoney = tx.type === 'MONEY';
  const [form, setForm] = useState(() => toForm(tx));
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });
  const invalid = (name) => (fieldErrors[name] ? 'is-invalid' : '');

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setFieldErrors({});
    try {
      const body = { ...form, dueDate: form.dueDate || null, amount: isMoney ? form.amount || null : null };
      onSaved(await updateTransaction(tx.id, body));
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <form className="card card-body shadow-sm border-0" onSubmit={handleSave} noValidate>
      <ErrorAlert message={error} onClose={() => setError('')} />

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
        <button type="button" className="btn btn-outline-secondary" onClick={onCancel}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={saving}>
          {saving && <span className="spinner-border spinner-border-sm me-2" />}
          Save changes
        </button>
      </div>
    </form>
  );
}
