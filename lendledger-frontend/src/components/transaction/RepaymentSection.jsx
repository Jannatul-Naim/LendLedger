// Money records: progress bar, repayment history and (for the owner of an open record)
// a form to record a new repayment.
import { useState } from 'react';
import { addRepayment } from '../../api/transactionApi';
import ErrorAlert from '../ErrorAlert';
import { formatDate, formatMoney, getErrorMessage, getFieldErrors, todayISO } from '../../utils/format';

export default function RepaymentSection({ tx, repayments, canAdd, onChanged }) {
  const { amount, paidAmount, remainingAmount } = tx.money;
  const percent = Math.min(100, Math.round((Number(paidAmount) / Number(amount)) * 100));

  const emptyForm = { amount: '', paidDate: todayISO(), note: '' };
  const [form, setForm] = useState(emptyForm);
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });
  const invalid = (name) => (fieldErrors[name] ? 'is-invalid' : '');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setFieldErrors({});
    try {
      const updated = await addRepayment(tx.id, { ...form, amount: form.amount || null, note: form.note || null });
      setForm(emptyForm);
      onChanged(updated);
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="card shadow-sm border-0 mt-3">
      <div className="card-header bg-white fw-semibold">
        <i className="bi bi-cash-stack me-2" />Repayments
      </div>
      <div className="card-body">
        <div className="d-flex justify-content-between small mb-1">
          <span>Paid {formatMoney(paidAmount)} of {formatMoney(amount)}</span>
          <span className="fw-semibold">{percent}%</span>
        </div>
        <div className="progress mb-3" role="progressbar" aria-label="Repaid" aria-valuenow={percent}
             aria-valuemin="0" aria-valuemax="100" style={{ height: 10 }}>
          <div className={`progress-bar ${percent === 100 ? 'bg-success' : ''}`} style={{ width: `${percent}%` }} />
        </div>

        {/* ---------- history ---------- */}
        {repayments === null ? (
          <div className="text-muted small">Loading history...</div>
        ) : repayments.length === 0 ? (
          <div className="text-muted small">No repayments yet.</div>
        ) : (
          <ul className="list-group list-group-flush mb-2">
            {repayments.map((r) => (
              <li key={r.id} className="list-group-item px-0 d-flex justify-content-between align-items-start gap-2">
                <div style={{ minWidth: 0 }}>
                  <div className="fw-semibold">{formatMoney(r.amount)}</div>
                  {r.note && <div className="small text-muted text-break">{r.note}</div>}
                </div>
                <span className="small text-muted text-nowrap">{formatDate(r.paidDate)}</span>
              </li>
            ))}
          </ul>
        )}

        {/* ---------- add form (owner + open record only) ---------- */}
        {canAdd && (
          <form className="border-top pt-3 mt-2" onSubmit={handleSubmit} noValidate>
            <ErrorAlert message={error} onClose={() => setError('')} />
            <div className="row g-2 align-items-start">
              <div className="col-sm-4">
                <label className="form-label small" htmlFor="rp-amount">Amount (৳)</label>
                <div className="input-group">
                  <input id="rp-amount" name="amount" type="number" min="0.01" step="0.01" max={remainingAmount}
                         className={`form-control ${invalid('amount')}`} value={form.amount} onChange={handleChange} />
                  <button type="button" className="btn btn-outline-secondary" title="Fill in the full remaining amount"
                          onClick={() => setForm({ ...form, amount: String(remainingAmount) })}>
                    All
                  </button>
                  <div className="invalid-feedback">{fieldErrors.amount}</div>
                </div>
              </div>
              <div className="col-sm-4">
                <label className="form-label small" htmlFor="rp-date">Paid on</label>
                <input id="rp-date" name="paidDate" type="date" max={todayISO()} min={tx.transactionDate}
                       className={`form-control ${invalid('paidDate')}`} value={form.paidDate} onChange={handleChange} />
                <div className="invalid-feedback">{fieldErrors.paidDate}</div>
              </div>
              <div className="col-sm-4">
                <label className="form-label small" htmlFor="rp-note">Note (optional)</label>
                <input id="rp-note" name="note" maxLength={500} className="form-control"
                       value={form.note} onChange={handleChange} />
              </div>
            </div>
            <div className="text-end mt-2">
              <button type="submit" className="btn btn-success" disabled={saving}>
                {saving && <span className="spinner-border spinner-border-sm me-2" />}
                <i className="bi bi-plus-lg me-1" />Record repayment
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
