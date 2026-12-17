// One group (Update 3): members and balances, suggested payments ("settle up",
// calculated by the Python service), expenses, payments and the Excel export.
// The page reloads by itself when a live notification about this group arrives.
import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  addMember, addSettlement, deleteExpense, deleteGroup, deleteSettlement, getCandidates, getExpenses,
  getGroup, getSettlements, getSettleUp, removeMember, updateGroup,
} from '../api/groupApi';
import { downloadGroupReport } from '../api/reportApi';
import { useAuth } from '../context/AuthContext';
import { useRealtimeEvent } from '../context/RealtimeContext';
import BalanceText from '../components/group/BalanceText';
import ExpenseForm from '../components/group/ExpenseForm';
import SettlementForm from '../components/group/SettlementForm';
import ErrorAlert from '../components/ErrorAlert';
import Loading from '../components/Loading';
import { SPLIT_TYPES } from '../utils/constants';
import { formatDate, formatMoney, getErrorMessage, todayISO } from '../utils/format';

export default function GroupDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const myId = user?.id;

  const [group, setGroup] = useState(null);
  const [expenses, setExpenses] = useState([]);
  const [settlements, setSettlements] = useState([]);
  const [settleUp, setSettleUp] = useState(null);
  const [settleUpError, setSettleUpError] = useState('');
  const [candidates, setCandidates] = useState([]);
  const [newMemberId, setNewMemberId] = useState('');
  const [form, setForm] = useState(null);         // null | 'expense' | 'payment'
  const [editing, setEditing] = useState(false);
  const [names, setNames] = useState({ name: '', description: '' });
  const [error, setError] = useState('');
  const [notFound, setNotFound] = useState(false);
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    Promise.all([getGroup(id), getExpenses(id), getSettlements(id)])
      .then(([g, e, s]) => {
        setGroup(g);
        setExpenses(e);
        setSettlements(s);
        if (g.owner) getCandidates(id).then(setCandidates).catch(() => setCandidates([]));
      })
      .catch((err) => {
        if (err.response?.status === 404) setNotFound(true);
        else setError(getErrorMessage(err));
      });
    // suggested payments come from the Python service - it may not be running
    getSettleUp(id)
      .then((data) => { setSettleUp(data); setSettleUpError(''); })
      .catch((err) => { setSettleUp(null); setSettleUpError(getErrorMessage(err)); });
  }, [id]);

  useEffect(load, [load]);

  // live update: somebody else added an expense / payment in this group
  useRealtimeEvent('notification', (n) => {
    if (n.link === `/groups/${id}`) load();
  });

  /** Run an action, then reload everything (or show the error). */
  const run = async (action) => {
    setBusy(true);
    setError('');
    try {
      await action();
      load();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  if (notFound) {
    return (
      <div className="text-center py-5">
        <h1 className="h4">Group not found</h1>
        <p className="text-muted">It does not exist or you are not a member.</p>
        <Link to="/groups" className="btn btn-primary">Back to groups</Link>
      </div>
    );
  }
  if (!group) return error ? <ErrorAlert message={error} /> : <Loading />;

  const membersById = Object.fromEntries(group.members.map((m) => [m.userId, m]));

  const recordSuggested = (t) => {
    const other = t.fromUserId === myId ? t.toName : t.fromName;
    const text = t.fromUserId === myId ? `you paid ${other}` : `${other} paid you`;
    if (window.confirm(`Record that ${text} ${formatMoney(t.amount)} today?`)) {
      run(() => addSettlement(id, { fromUserId: t.fromUserId, toUserId: t.toUserId, amount: t.amount, settledDate: todayISO() }));
    }
  };

  const leaveOrRemove = (member) => {
    const leaving = member.userId === myId;
    const question = leaving ? 'Leave this group?' : `Remove ${member.fullName} from the group?`;
    if (!window.confirm(question)) return;
    if (leaving) {
      setBusy(true);
      removeMember(id, myId).then(() => navigate('/groups')).catch((err) => { setError(getErrorMessage(err)); setBusy(false); });
    } else {
      run(() => removeMember(id, member.userId));
    }
  };

  const removeGroup = () => {
    if (!window.confirm(`Delete "${group.name}" with all its expenses and payments?`)) return;
    setBusy(true);
    deleteGroup(id).then(() => navigate('/groups')).catch((err) => { setError(getErrorMessage(err)); setBusy(false); });
  };

  const exportExcel = () => run(() => downloadGroupReport(id));

  const saveNames = (e) => {
    e.preventDefault();
    run(async () => { await updateGroup(id, names); setEditing(false); });
  };

  return (
    <>
      <Link to="/groups" className="small text-decoration-none"><i className="bi bi-arrow-left me-1" />Groups</Link>

      {/* ---------- header ---------- */}
      <div className="d-flex flex-wrap justify-content-between align-items-start gap-2 mt-1 mb-3">
        {editing ? (
          <form className="d-flex flex-wrap gap-2 flex-grow-1" onSubmit={saveNames}>
            <input className="form-control" style={{ maxWidth: 280 }} value={names.name} maxLength={100}
              aria-label="Group name" onChange={(e) => setNames({ ...names, name: e.target.value })} />
            <input className="form-control" style={{ maxWidth: 360 }} value={names.description} maxLength={500}
              aria-label="Description" placeholder="Description" onChange={(e) => setNames({ ...names, description: e.target.value })} />
            <button type="submit" className="btn btn-primary" disabled={busy}>Save</button>
            <button type="button" className="btn btn-outline-secondary" onClick={() => setEditing(false)}>Cancel</button>
          </form>
        ) : (
          <div>
            <h1 className="h3 mb-0">{group.name}</h1>
            <div className="small text-muted">
              {group.description && <>{group.description} · </>}
              owner {group.owner ? 'you' : group.ownerName} · {formatMoney(group.totalExpenses)} spent in {group.expenseCount} expense{group.expenseCount === 1 ? '' : 's'}
            </div>
            <div className="mt-1"><BalanceText value={group.myBalance} me /></div>
          </div>
        )}
        {!editing && (
          <div className="d-flex flex-wrap gap-2">
            <button type="button" className="btn btn-outline-success" onClick={exportExcel} disabled={busy}>
              <i className="bi bi-file-earmark-excel me-1" />Excel
            </button>
            {group.owner ? (
              <>
                <button type="button" className="btn btn-outline-secondary" aria-label="Edit group"
                  onClick={() => { setNames({ name: group.name, description: group.description || '' }); setEditing(true); }}>
                  <i className="bi bi-pencil" />
                </button>
                <button type="button" className="btn btn-outline-danger" aria-label="Delete group" onClick={removeGroup} disabled={busy}>
                  <i className="bi bi-trash" />
                </button>
              </>
            ) : (
              <button type="button" className="btn btn-outline-danger" onClick={() => leaveOrRemove(membersById[myId])} disabled={busy}>
                <i className="bi bi-box-arrow-right me-1" />Leave
              </button>
            )}
          </div>
        )}
      </div>

      <ErrorAlert message={error} onClose={() => setError('')} />

      <div className="row g-3 mb-3">
        {/* ---------- balances ---------- */}
        <div className="col-lg-7">
          <div className="card shadow-sm border-0 h-100">
            <div className="card-header bg-white fw-semibold">Members and balances</div>
            <ul className="list-group list-group-flush">
              {group.balances.map((b) => {
                const member = membersById[b.userId];
                return (
                  <li key={b.userId} className="list-group-item">
                    <div className="d-flex justify-content-between align-items-center gap-2">
                      <div className="min-w-0">
                        <span className="fw-semibold">{b.userId === myId ? 'You' : b.name}</span>
                        {member?.owner && <span className="badge text-bg-light border ms-2">Owner</span>}
                        {!b.member && <span className="badge text-bg-light border ms-2">Left the group</span>}
                        <div className="small text-muted">
                          paid {formatMoney(b.paid)} · share {formatMoney(b.share)}
                        </div>
                      </div>
                      <div className="text-end small d-flex align-items-center gap-2 flex-shrink-0">
                        <BalanceText value={b.net} me={b.userId === myId} />
                        {group.owner && member && !member.owner && (
                          <button type="button" className="btn btn-sm btn-link text-danger p-0" aria-label={`Remove ${b.name}`}
                            title="Remove from group" onClick={() => leaveOrRemove(member)} disabled={busy}>
                            <i className="bi bi-person-dash" />
                          </button>
                        )}
                      </div>
                    </div>
                  </li>
                );
              })}
            </ul>
            {group.owner && (
              <div className="card-footer bg-white">
                {candidates.length === 0 ? (
                  <div className="small text-muted">All your linked contacts are already in this group.</div>
                ) : (
                  <div className="d-flex gap-2">
                    <select className="form-select form-select-sm" value={newMemberId} aria-label="New member"
                      onChange={(e) => setNewMemberId(e.target.value)}>
                      <option value="">Add a member...</option>
                      {candidates.map((c) => <option key={c.userId} value={c.userId}>{c.fullName}</option>)}
                    </select>
                    <button type="button" className="btn btn-sm btn-primary text-nowrap" disabled={!newMemberId || busy}
                      onClick={() => run(async () => { await addMember(id, Number(newMemberId)); setNewMemberId(''); })}>
                      <i className="bi bi-person-plus me-1" />Add
                    </button>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>

        {/* ---------- settle up ---------- */}
        <div className="col-lg-5">
          <div className="card shadow-sm border-0 h-100">
            <div className="card-header bg-white fw-semibold">
              <i className="bi bi-arrow-left-right me-2" />Settle up
            </div>
            <div className="card-body">
              {settleUpError && (
                <div className="alert alert-warning small mb-0">
                  <div className="fw-semibold">Suggestions are not available</div>
                  {settleUpError}
                </div>
              )}
              {settleUp && settleUp.transfers.length === 0 && (
                <div className="text-muted small"><i className="bi bi-check-circle me-1" />Everybody is settled. 🎉</div>
              )}
              {settleUp && settleUp.transfers.length > 0 && (
                <>
                  <div className="small text-muted mb-2">The fewest payments that make everyone even:</div>
                  <ul className="list-unstyled mb-0">
                    {settleUp.transfers.map((t) => {
                      const mine = t.fromUserId === myId || t.toUserId === myId;
                      return (
                        <li key={`${t.fromUserId}-${t.toUserId}`} className="d-flex justify-content-between align-items-center gap-2 py-1 border-bottom">
                          <span>
                            <span className="fw-semibold">{t.fromUserId === myId ? 'You' : t.fromName}</span>
                            <i className="bi bi-arrow-right mx-1" />
                            <span className="fw-semibold">{t.toUserId === myId ? 'you' : t.toName}</span>
                            <span className="ms-1">{formatMoney(t.amount)}</span>
                          </span>
                          {mine && (
                            <button type="button" className="btn btn-sm btn-outline-success text-nowrap" disabled={busy}
                              onClick={() => recordSuggested(t)}>
                              Mark paid
                            </button>
                          )}
                        </li>
                      );
                    })}
                  </ul>
                </>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* ---------- add forms ---------- */}
      {form === null && (
        <div className="d-flex flex-wrap gap-2 mb-3">
          <button type="button" className="btn btn-primary" onClick={() => setForm('expense')}>
            <i className="bi bi-receipt me-1" />Add expense
          </button>
          {group.members.length > 1 && (
            <button type="button" className="btn btn-outline-success" onClick={() => setForm('payment')}>
              <i className="bi bi-cash-stack me-1" />Record a payment
            </button>
          )}
        </div>
      )}
      {form === 'expense' && (
        <ExpenseForm groupId={id} members={group.members} myId={myId}
          onCancel={() => setForm(null)} onAdded={() => { setForm(null); load(); }} />
      )}
      {form === 'payment' && (
        <SettlementForm groupId={id} members={group.members} myId={myId}
          onCancel={() => setForm(null)} onAdded={() => { setForm(null); load(); }} />
      )}

      {/* ---------- expenses ---------- */}
      <div className="card shadow-sm border-0 mb-3">
        <div className="card-header bg-white fw-semibold">Expenses</div>
        {expenses.length === 0 ? (
          <div className="card-body text-muted small">No expenses yet.</div>
        ) : (
          <ul className="list-group list-group-flush">
            {expenses.map((e) => (
              <li key={e.id} className="list-group-item">
                <div className="d-flex justify-content-between gap-2">
                  <div className="min-w-0">
                    <div className="fw-semibold">{e.description}</div>
                    <div className="small text-muted">
                      {formatDate(e.expenseDate)} · paid by {e.paidByUserId === myId ? 'you' : e.paidByName}
                      {' · '}<span className="badge text-bg-light border">{SPLIT_TYPES[e.splitType]?.label}</span>
                    </div>
                    <div className="small text-muted">
                      {e.shares.map((s) => `${s.userId === myId ? 'You' : s.fullName.split(' ')[0]} ${formatMoney(s.amount)}`).join(' · ')}
                    </div>
                    {e.note && <div className="small fst-italic text-muted">{e.note}</div>}
                  </div>
                  <div className="text-end">
                    <div className="fw-semibold text-nowrap">{formatMoney(e.amount)}</div>
                    {e.canDelete && (
                      <button type="button" className="btn btn-sm btn-link text-danger p-0" aria-label={`Delete ${e.description}`}
                        disabled={busy} onClick={() => window.confirm(`Delete "${e.description}"?`) && run(() => deleteExpense(id, e.id))}>
                        <i className="bi bi-trash" />
                      </button>
                    )}
                  </div>
                </div>
              </li>
            ))}
          </ul>
        )}
      </div>

      {/* ---------- payments ---------- */}
      <div className="card shadow-sm border-0">
        <div className="card-header bg-white fw-semibold">Payments</div>
        {settlements.length === 0 ? (
          <div className="card-body text-muted small">No payments recorded yet.</div>
        ) : (
          <ul className="list-group list-group-flush">
            {settlements.map((s) => (
              <li key={s.id} className="list-group-item d-flex justify-content-between align-items-center gap-2">
                <div>
                  <span className="fw-semibold">{s.fromUserId === myId ? 'You' : s.fromName}</span>
                  <i className="bi bi-arrow-right mx-1" />
                  <span className="fw-semibold">{s.toUserId === myId ? 'you' : s.toName}</span>
                  <div className="small text-muted">
                    {formatDate(s.settledDate)}{s.note && ` · ${s.note}`}
                  </div>
                </div>
                <div className="text-end">
                  <div className="fw-semibold text-nowrap">{formatMoney(s.amount)}</div>
                  {s.canDelete && (
                    <button type="button" className="btn btn-sm btn-link text-danger p-0" aria-label="Delete payment"
                      disabled={busy} onClick={() => window.confirm('Delete this payment?') && run(() => deleteSettlement(id, s.id))}>
                      <i className="bi bi-trash" />
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </div>
    </>
  );
}
