// "New group" dialog. Members can be chosen from the people you can chat with
// (= linked contacts) - the same rule the backend checks.
import { useEffect, useState } from 'react';
import { createGroup } from '../../api/groupApi';
import { getConversations } from '../../api/chatApi';
import { getErrorMessage, getFieldErrors } from '../../utils/format';
import ErrorAlert from '../ErrorAlert';

export default function CreateGroupModal({ show, onClose, onCreated }) {
  const [form, setForm] = useState({ name: '', description: '' });
  const [people, setPeople] = useState([]);
  const [selected, setSelected] = useState([]);
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!show) return;
    setForm({ name: '', description: '' });
    setSelected([]);
    setError('');
    setFieldErrors({});
    getConversations()
      .then((list) => setPeople([...list].sort((a, b) => a.fullName.localeCompare(b.fullName))))
      .catch(() => setPeople([]));
  }, [show]);

  if (!show) return null;

  const toggle = (userId) =>
    setSelected(selected.includes(userId) ? selected.filter((id) => id !== userId) : [...selected, userId]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setFieldErrors({});
    try {
      const group = await createGroup({ ...form, memberIds: selected });
      onCreated(group);
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <div className="modal-backdrop-custom" onClick={onClose} />
      <div className="modal d-block" tabIndex="-1" role="dialog" aria-modal="true">
        <div className="modal-dialog modal-dialog-centered modal-dialog-scrollable">
          <form className="modal-content" onSubmit={handleSubmit} noValidate>
            <div className="modal-header">
              <h5 className="modal-title">New group</h5>
              <button type="button" className="btn-close" aria-label="Close" onClick={onClose} />
            </div>
            <div className="modal-body">
              <ErrorAlert message={error} />
              <div className="mb-3">
                <label htmlFor="group-name" className="form-label">Name *</label>
                <input id="group-name" className={`form-control ${fieldErrors.name ? 'is-invalid' : ''}`}
                  value={form.name} maxLength={100} autoFocus placeholder="e.g. Cox's Bazar Trip"
                  onChange={(e) => setForm({ ...form, name: e.target.value })} />
                <div className="invalid-feedback">{fieldErrors.name}</div>
              </div>
              <div className="mb-3">
                <label htmlFor="group-description" className="form-label">Description</label>
                <input id="group-description" className="form-control" value={form.description} maxLength={500}
                  onChange={(e) => setForm({ ...form, description: e.target.value })} />
              </div>
              <div className="form-label">Members</div>
              <div className="small text-muted mb-2">You are added automatically. You can add more people later.</div>
              {people.length === 0 ? (
                <div className="small text-muted">
                  <i className="bi bi-info-circle me-1" />
                  Only registered users who are your linked contacts can be added.
                </div>
              ) : (
                <div className="list-group">
                  {people.map((p) => (
                    <label key={p.userId} className="list-group-item d-flex align-items-center gap-2">
                      <input type="checkbox" className="form-check-input m-0" checked={selected.includes(p.userId)}
                        onChange={() => toggle(p.userId)} />
                      {p.fullName}
                    </label>
                  ))}
                </div>
              )}
            </div>
            <div className="modal-footer">
              <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving && <span className="spinner-border spinner-border-sm me-2" />}
                Create group
              </button>
            </div>
          </form>
        </div>
      </div>
    </>
  );
}
