// Admin overview (Update 3) - only for users with the ADMIN role.
// Shows system-wide counts and the user list; never other people's records or messages.
import { useEffect, useState } from 'react';
import { getAdminOverview, getAdminUsers } from '../api/adminApi';
import ErrorAlert from '../components/ErrorAlert';
import Loading from '../components/Loading';
import Pagination from '../components/Pagination';
import { STATUSES } from '../utils/constants';
import { formatDate, getErrorMessage } from '../utils/format';

const TILES = [
  { key: 'users', label: 'Users', icon: 'bi-person' },
  { key: 'transactions', label: 'Lend/borrow records', icon: 'bi-journal-text' },
  { key: 'contacts', label: 'Contacts', icon: 'bi-people' },
  { key: 'groups', label: 'Groups', icon: 'bi-collection' },
  { key: 'groupExpenses', label: 'Group expenses', icon: 'bi-receipt' },
  { key: 'chatMessages', label: 'Chat messages', icon: 'bi-chat-dots' },
  { key: 'notifications', label: 'Notifications', icon: 'bi-bell' },
  { key: 'admins', label: 'Admins', icon: 'bi-shield-lock' },
];

export default function AdminPage() {
  const [overview, setOverview] = useState(null);
  const [users, setUsers] = useState(null);
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [error, setError] = useState('');

  useEffect(() => {
    getAdminOverview().then(setOverview).catch((err) => setError(getErrorMessage(err)));
  }, []);

  useEffect(() => {
    getAdminUsers({ q: search || undefined, page, size: 10 })
      .then(setUsers)
      .catch((err) => setError(getErrorMessage(err)));
  }, [search, page]);

  return (
    <>
      <h1 className="h3 mb-1">Admin</h1>
      <p className="text-muted">System overview. Admins see counts only - never the content of people's records.</p>
      <ErrorAlert message={error} />

      {!overview && !error && <Loading />}
      {overview && (
        <>
          <div className="row g-3 mb-3">
            {TILES.map((t) => (
              <div className="col-6 col-md-3" key={t.key}>
                <div className="card h-100 shadow-sm border-0">
                  <div className="card-body">
                    <div className="small text-muted"><i className={`bi ${t.icon} me-1`} />{t.label}</div>
                    <div className="fs-4 fw-semibold">{overview[t.key]}</div>
                  </div>
                </div>
              </div>
            ))}
          </div>
          <div className="card shadow-sm border-0 mb-3">
            <div className="card-header bg-white fw-semibold">Records per status</div>
            <div className="card-body d-flex flex-wrap gap-2">
              {Object.entries(overview.transactionsByStatus).map(([status, count]) => (
                <span key={status} className={`badge text-bg-${STATUSES[status]?.color || 'secondary'} fs-6 fw-normal`}>
                  {STATUSES[status]?.label || status}: {count}
                </span>
              ))}
            </div>
          </div>
        </>
      )}

      <div className="card shadow-sm border-0">
        <div className="card-header bg-white d-flex flex-wrap justify-content-between align-items-center gap-2">
          <span className="fw-semibold">Users</span>
          <input type="search" className="form-control form-control-sm" style={{ maxWidth: 260 }}
            placeholder="Search name, email or phone" aria-label="Search users" defaultValue={search}
            onKeyDown={(e) => { if (e.key === 'Enter') { setPage(0); setSearch(e.target.value.trim()); } }} />
        </div>
        {!users ? <Loading /> : (
          <div className="table-responsive">
            <table className="table table-hover align-middle mb-0">
              <thead className="table-light">
                <tr>
                  <th>Name</th>
                  <th className="d-none d-md-table-cell">Email</th>
                  <th>Role</th>
                  <th className="text-end">Records</th>
                  <th className="text-end d-none d-sm-table-cell">Contacts</th>
                  <th className="text-end d-none d-sm-table-cell">Groups</th>
                  <th className="d-none d-lg-table-cell">Joined</th>
                </tr>
              </thead>
              <tbody>
                {users.content.map((u) => (
                  <tr key={u.id}>
                    <td>{u.fullName}<div className="small text-muted d-md-none">{u.email}</div></td>
                    <td className="d-none d-md-table-cell">{u.email}</td>
                    <td><span className={`badge ${u.role === 'ADMIN' ? 'text-bg-dark' : 'text-bg-light border'}`}>{u.role}</span></td>
                    <td className="text-end">{u.transactionCount}</td>
                    <td className="text-end d-none d-sm-table-cell">{u.contactCount}</td>
                    <td className="text-end d-none d-sm-table-cell">{u.groupCount}</td>
                    <td className="d-none d-lg-table-cell">{formatDate(u.createdAt)}</td>
                  </tr>
                ))}
                {users.content.length === 0 && (
                  <tr><td colSpan="7" className="text-center text-muted py-4">No users found.</td></tr>
                )}
              </tbody>
            </table>
          </div>
        )}
        {users && users.totalPages > 1 && (
          <div className="card-footer bg-white d-flex justify-content-end">
            <Pagination pageData={users} onPageChange={setPage} />
          </div>
        )}
      </div>
    </>
  );
}
