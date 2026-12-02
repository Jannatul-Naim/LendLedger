// Page frame for logged-in users.
// - PC / tablet (>= 768px): dark sidebar on the left.
// - Phone (< 768px): top navbar with a hamburger button that opens a collapsible menu.
// The page content is rendered by <Outlet /> (React Router).
import { useState } from 'react';
import { Link, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { fileUrl } from '../../utils/format';
import NavMenu from './NavMenu';

function UserBox({ user, onLogout }) {
  return (
    <div className="d-flex align-items-center gap-2 text-white">
      {user?.profilePhotoUrl ? (
        <img src={fileUrl(user.profilePhotoUrl)} alt="" width="36" height="36" className="rounded-circle object-fit-cover" />
      ) : (
        <i className="bi bi-person-circle fs-3" />
      )}
      <div className="flex-grow-1 small text-truncate" style={{ minWidth: 0 }}>
        <div className="fw-semibold text-truncate">{user?.fullName}</div>
        <div className="text-white-50 text-truncate">{user?.email}</div>
      </div>
      <button type="button" className="btn btn-sm btn-outline-light" onClick={onLogout} title="Log out">
        <i className="bi bi-box-arrow-right" />
      </button>
    </div>
  );
}

export default function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const brand = (
    <Link to="/" className="navbar-brand fw-bold text-white text-decoration-none" onClick={() => setMenuOpen(false)}>
      <i className="bi bi-journal-bookmark-fill me-2" />
      LendLedger
    </Link>
  );

  return (
    <div className="d-md-flex">
      {/* ---------- Sidebar (PC) ---------- */}
      <aside className="app-sidebar bg-dark d-none d-md-flex flex-column p-3 flex-shrink-0">
        <div className="mb-4 fs-5">{brand}</div>
        <NavMenu />
        <div className="mt-auto pt-3 border-top border-secondary">
          <UserBox user={user} onLogout={handleLogout} />
        </div>
      </aside>

      {/* ---------- Top bar + collapsible menu (phone) ---------- */}
      <nav className="navbar navbar-dark bg-dark d-md-none sticky-top">
        <div className="container-fluid">
          {brand}
          <button
            className="navbar-toggler"
            type="button"
            aria-label="Toggle navigation"
            aria-expanded={menuOpen}
            onClick={() => setMenuOpen(!menuOpen)}
          >
            <span className="navbar-toggler-icon" />
          </button>
          <div className={`collapse navbar-collapse mobile-menu ${menuOpen ? 'show' : ''}`}>
            <div className="py-2">
              <NavMenu onNavigate={() => setMenuOpen(false)} />
              <div className="pt-3 mt-2 border-top border-secondary">
                <UserBox user={user} onLogout={handleLogout} />
              </div>
            </div>
          </div>
        </div>
      </nav>

      {/* ---------- Page content ---------- */}
      <main className="app-main flex-grow-1 p-3 p-md-4">
        <Outlet />
      </main>
    </div>
  );
}
