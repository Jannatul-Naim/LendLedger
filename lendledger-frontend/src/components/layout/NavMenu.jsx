// The navigation links, shared by the desktop sidebar and the mobile menu.
import { NavLink } from 'react-router-dom';

const LINKS = [
  { to: '/', label: 'Home', icon: 'bi-house', end: true },
  { to: '/transactions', label: 'Transactions', icon: 'bi-journal-text', end: true },
  { to: '/transactions/new/money', label: 'Add money record', icon: 'bi-cash-coin' },
  { to: '/transactions/new/item', label: 'Add item record', icon: 'bi-box-seam' },
  { to: '/contacts', label: 'Contacts', icon: 'bi-people' },
  { to: '/profile', label: 'Profile', icon: 'bi-person-circle' },
];

export default function NavMenu({ onNavigate }) {
  return (
    <ul className="nav nav-pills flex-column gap-1">
      {LINKS.map((link) => (
        <li className="nav-item" key={link.to}>
          <NavLink to={link.to} end={link.end ?? false} className="nav-link" onClick={onNavigate}>
            <i className={`bi ${link.icon} me-2`} />
            {link.label}
          </NavLink>
        </li>
      ))}
    </ul>
  );
}
