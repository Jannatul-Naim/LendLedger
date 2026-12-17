// Profile page card: turn browser (push) notifications on or off for THIS browser.
import { useEffect, useState } from 'react';
import { disablePush, enablePush, getPushStatus } from '../utils/push';
import { getErrorMessage } from '../utils/format';

const TEXT = {
  unsupported: 'This browser does not support push notifications.',
  denied: 'Notifications are blocked for this site. Allow them in the browser settings (lock icon next to the address).',
  enabled: 'On - you get a system notification even when LendLedger is closed.',
  disabled: 'Off - you only see notifications while LendLedger is open.',
};

export default function PushToggleCard() {
  const [status, setStatus] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    getPushStatus().then(setStatus).catch(() => setStatus('unsupported'));
  }, []);

  const toggle = async () => {
    setBusy(true);
    setError('');
    try {
      if (status === 'enabled') await disablePush();
      else await enablePush();
    } catch (err) {
      setError(err.response ? getErrorMessage(err) : err.message);
    } finally {
      setStatus(await getPushStatus().catch(() => 'unsupported'));
      setBusy(false);
    }
  };

  return (
    <div className="card shadow-sm border-0">
      <div className="card-body">
        <h2 className="h5">
          <i className="bi bi-bell me-2" />Browser notifications
        </h2>
        <p className="small text-muted mb-2">{status ? TEXT[status] : 'Checking...'}</p>
        {error && <div className="alert alert-danger py-2 small">{error}</div>}
        {(status === 'enabled' || status === 'disabled') && (
          <div className="form-check form-switch">
            <input
              id="push-switch"
              type="checkbox"
              role="switch"
              className="form-check-input"
              checked={status === 'enabled'}
              disabled={busy}
              onChange={toggle}
            />
            <label className="form-check-label" htmlFor="push-switch">
              Notify me in this browser
            </label>
          </div>
        )}
      </div>
    </div>
  );
}
