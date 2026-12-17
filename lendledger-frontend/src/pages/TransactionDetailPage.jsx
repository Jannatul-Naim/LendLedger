// One record with everything you can do with it.
//
// The OWNER (who created it) can:      edit / delete (while PENDING_CONFIRMATION or ACTIVE),
//                                      record repayments, mark an item returned,
//                                      cancel, and send a reminder to a linked contact.
// The OTHER PERSON (counterparty) can: see it from their own side, confirm or reject it.
//
// The backend checks every rule again - the buttons only hide actions that would fail.
// The page also refreshes itself when a live notification about this record arrives.
import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  cancelTransaction,
  confirmTransaction,
  deleteTransaction,
  getRepayments,
  getTransaction,
  rejectTransaction,
  sendReminder,
} from '../api/transactionApi';
import ErrorAlert from '../components/ErrorAlert';
import Loading from '../components/Loading';
import StatusBadge from '../components/StatusBadge';
import EditTransactionForm from '../components/transaction/EditTransactionForm';
import RepaymentSection from '../components/transaction/RepaymentSection';
import ReturnItemForm from '../components/transaction/ReturnItemForm';
import { useRealtimeEvent } from '../context/RealtimeContext';
import { DIRECTIONS, OPEN_STATUSES } from '../utils/constants';
import { fileUrl, formatDate, formatMoney, getErrorMessage, todayISO } from '../utils/format';
import { viewOf } from '../utils/perspective';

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
  const [repayments, setRepayments] = useState(null);
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');
  const [editing, setEditing] = useState(false);
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    getTransaction(id)
      .then((record) => {
        setTx(record);
        if (record.type === 'MONEY') {
          getRepayments(id).then(setRepayments).catch(() => setRepayments([]));
        }
      })
      .catch((err) => setError(getErrorMessage(err)));
  }, [id]);

  useEffect(() => {
    setTx(null);
    setRepayments(null);
    setEditing(false);
    setInfo('');
    load();
  }, [load]);

  // A live notification about THIS record (confirmed, repayment, ...) -> reload it.
  useRealtimeEvent('notification', (notification) => {
    if (notification.link === `/transactions/${id}`) load();
  });

  if (!tx) return error ? <ErrorAlert message={error} /> : <Loading />;

  const isMoney = tx.type === 'MONEY';
  const view = viewOf(tx);
  const direction = DIRECTIONS[view.direction];
  const isOpen = OPEN_STATUSES.includes(tx.status);
  const isPending = tx.status === 'PENDING_CONFIRMATION';
  const canCancel = view.mine && (isPending || tx.status === 'ACTIVE');
  const canRemind = view.mine && tx.contactLinked && isOpen;
  const remindedToday = tx.lastReminderDate === todayISO();

  /** Run an action, show its result, keep the page in sync. */
  const run = async (action, successText) => {
    setBusy(true);
    setError('');
    setInfo('');
    try {
      const updated = await action();
      if (updated) setTx(updated);
      if (successText) setInfo(successText);
      if (isMoney) getRepayments(tx.id).then(setRepayments).catch(() => {});
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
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

  const handleCancel = () => {
    if (!window.confirm('Cancel this record? A cancelled record cannot be re-opened.')) return;
    run(() => cancelTransaction(tx.id), 'The record was cancelled.');
  };

  const handleReject = () => {
    if (!window.confirm(`Reject this record? ${tx.ownerName} will be told and the record will be cancelled.`)) return;
    run(() => rejectTransaction(tx.id), 'You rejected this record.');
  };

  const afterChange = (updated) => {
    setTx(updated);
    setInfo('Saved.');
    if (isMoney) getRepayments(tx.id).then(setRepayments).catch(() => {});
  };

  if (editing) {
    return (
      <div className="mx-auto" style={{ maxWidth: 760 }}>
        <h1 className="h4 my-3">Edit record</h1>
        <EditTransactionForm
          tx={tx}
          onCancel={() => setEditing(false)}
          onSaved={(updated) => {
            setTx(updated);
            setEditing(false);
          }}
        />
      </div>
    );
  }

  return (
    <div className="mx-auto" style={{ maxWidth: 760 }}>
      <Link to={view.mine ? '/transactions' : '/shared'} className="small text-decoration-none">
        <i className="bi bi-arrow-left" /> {view.mine ? 'Transactions' : 'Shared with me'}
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
      {info && (
        <div className="alert alert-success py-2 alert-dismissible">
          <i className="bi bi-check-circle me-2" />{info}
          <button type="button" className="btn-close" aria-label="Close" onClick={() => setInfo('')} />
        </div>
      )}

      {/* ---------- counterparty: shared record banner + confirm / reject ---------- */}
      {!view.mine && (
        <div className={`alert ${isPending ? 'alert-primary' : 'alert-light border'}`}>
          <i className="bi bi-people-fill me-2" />
          <strong>{tx.ownerName}</strong> added this record with you as the other person.
          {isPending ? (
            <>
              <div className="mt-1">Is it correct? Confirm it so both of you track the same record.</div>
              <div className="d-flex flex-wrap gap-2 mt-2">
                <button type="button" className="btn btn-success" disabled={busy}
                        onClick={() => run(() => confirmTransaction(tx.id), 'Thanks! The record is now active.')}>
                  <i className="bi bi-check-lg me-1" />Confirm
                </button>
                <button type="button" className="btn btn-outline-danger" disabled={busy} onClick={handleReject}>
                  <i className="bi bi-x-lg me-1" />Reject
                </button>
              </div>
            </>
          ) : (
            <span> Only {tx.ownerName} can change it.</span>
          )}
        </div>
      )}

      {view.mine && isPending && (
        <div className="alert alert-secondary py-2">
          <i className="bi bi-hourglass-split me-2" />
          Waiting for <strong>{tx.contactName}</strong> to confirm this record.
        </div>
      )}

      {tx.pastDue && (
        <div className="alert alert-warning">
          <i className="bi bi-alarm me-2" />The due date ({formatDate(tx.dueDate)}) has passed.
        </div>
      )}

      {/* ---------- details ---------- */}
      <div className="card shadow-sm border-0">
        <div className="card-body">
          {tx.item?.photoUrl && (
            <div className="text-center mb-3">
              <img src={fileUrl(tx.item.photoUrl)} alt={tx.item.itemName} className="img-fluid rounded item-photo" />
            </div>
          )}
          <Row label={view.mine ? 'Contact' : 'Recorded by'}>
            {view.mine ? <Link to={`/contacts/${tx.contactId}`}>{tx.contactName}</Link> : tx.ownerName}
            {view.mine && tx.contactLinked && (
              <span className="badge text-bg-light border ms-2" title="Registered LendLedger user">
                <i className="bi bi-link-45deg" /> linked
              </span>
            )}
            {(tx.counterpartyId || !view.mine) && (
              <Link to={`/chat/${view.mine ? tx.counterpartyId : tx.ownerId}`} className="btn btn-sm btn-outline-primary ms-2 py-0">
                <i className="bi bi-chat-dots me-1" />Chat
              </Link>
            )}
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
          {tx.lastReminderDate && <Row label="Last reminder">{formatDate(tx.lastReminderDate)}</Row>}
        </div>

        {/* ---------- owner actions ---------- */}
        {view.mine && (
          <div className="card-footer bg-white d-flex flex-wrap gap-2 justify-content-end align-items-center">
            {!tx.editable && !isOpen && (
              <span className="small text-muted me-auto">
                <i className="bi bi-lock me-1" />
                This record is {tx.status.toLowerCase().replace('_', ' ')} and can no longer be changed.
              </span>
            )}
            {canRemind && (
              <button type="button" className="btn btn-outline-info" disabled={busy || remindedToday}
                      title={remindedToday ? 'You can send one reminder per day' : `Send a reminder to ${tx.contactName}`}
                      onClick={() => run(() => sendReminder(tx.id), `Reminder sent to ${tx.contactName}.`)}>
                <i className="bi bi-bell me-1" />{remindedToday ? 'Reminded today' : 'Send reminder'}
              </button>
            )}
            {canCancel && (
              <button type="button" className="btn btn-outline-secondary" disabled={busy} onClick={handleCancel}>
                <i className="bi bi-slash-circle me-1" />Cancel record
              </button>
            )}
            {tx.editable && (
              <>
                <button type="button" className="btn btn-outline-primary" onClick={() => setEditing(true)}>
                  <i className="bi bi-pencil me-1" />Edit
                </button>
                <button type="button" className="btn btn-outline-danger" onClick={handleDelete}>
                  <i className="bi bi-trash me-1" />Delete
                </button>
              </>
            )}
          </div>
        )}
      </div>

      {/* ---------- repayments (money) / return (item) ---------- */}
      {isMoney && !isPending && tx.status !== 'CANCELLED' && (
        <RepaymentSection tx={tx} repayments={repayments} canAdd={view.mine && isOpen} onChanged={afterChange} />
      )}
      {!isMoney && view.mine && isOpen && <ReturnItemForm tx={tx} onChanged={afterChange} />}
    </div>
  );
}
