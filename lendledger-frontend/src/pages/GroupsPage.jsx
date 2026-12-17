// "My groups" (Update 3): every group I am a member of, with my balance in it.
import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { getGroups } from '../api/groupApi';
import CreateGroupModal from '../components/group/CreateGroupModal';
import BalanceText from '../components/group/BalanceText';
import ErrorAlert from '../components/ErrorAlert';
import Loading from '../components/Loading';
import { formatMoney, getErrorMessage } from '../utils/format';

export default function GroupsPage() {
  const navigate = useNavigate();
  const [groups, setGroups] = useState(null);
  const [error, setError] = useState('');
  const [showCreate, setShowCreate] = useState(false);

  useEffect(() => {
    getGroups()
      .then(setGroups)
      .catch((err) => setError(getErrorMessage(err)));
  }, []);

  return (
    <>
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
          <h1 className="h3 mb-0">Groups</h1>
          <div className="small text-muted">Share trip, flat or project costs and see who owes whom.</div>
        </div>
        <button type="button" className="btn btn-primary" onClick={() => setShowCreate(true)}>
          <i className="bi bi-plus-lg me-1" />New group
        </button>
      </div>

      <ErrorAlert message={error} />
      {groups === null && !error && <Loading />}

      {groups?.length === 0 && (
        <div className="card card-body shadow-sm border-0 text-center text-muted py-5">
          <i className="bi bi-people fs-1 mb-2" />
          <div className="fw-semibold">No groups yet</div>
          <div className="small">Create one and add your linked contacts.</div>
        </div>
      )}

      <div className="row g-3">
        {groups?.map((g) => (
          <div className="col-md-6 col-xl-4" key={g.id}>
            <Link to={`/groups/${g.id}`} className="card h-100 shadow-sm border-0 text-decoration-none text-body">
              <div className="card-body">
                <div className="d-flex justify-content-between align-items-start gap-2">
                  <h2 className="h6 mb-1 text-truncate">{g.name}</h2>
                  {g.owner && <span className="badge text-bg-light border">Owner</span>}
                </div>
                {g.description && <div className="small text-muted text-truncate">{g.description}</div>}
                <div className="small text-muted mt-2">
                  <i className="bi bi-people me-1" />{g.memberCount} member{g.memberCount === 1 ? '' : 's'}
                  <span className="mx-2">·</span>
                  {formatMoney(g.totalExpenses)} spent
                </div>
                <div className="mt-2"><BalanceText value={g.myBalance} me /></div>
              </div>
            </Link>
          </div>
        ))}
      </div>

      <CreateGroupModal
        show={showCreate}
        onClose={() => setShowCreate(false)}
        onCreated={(group) => navigate(`/groups/${group.id}`)}
      />
    </>
  );
}
