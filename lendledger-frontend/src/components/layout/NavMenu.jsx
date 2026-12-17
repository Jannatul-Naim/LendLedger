// The navigation links, shared by the desktop sidebar and the mobile menu.
// Chat and Notifications show live unread counters from RealtimeContext.
import { NavLink } from 'react-router-dom';
import { useRealtime } from '../../context/RealtimeContext';
import CountBadge from '../CountBadge';

const LINKS = [
  { to: '/', label: 'Home', icon: 'bi-house', end: true },
  { to: '/transactions', label: 'Transactions', icon: 'bi-journal-text', end: true },
  { to: '/shared', label: 'Shared with me', icon: 'bi-people-fill' },
  { to: '/transactions/new/money', label: 'Add money record', icon: 'bi-cash-coin' },
  { to: '/transactions/new/item', label: 'Add item record', icon: 'bi-box-seam' },
  { to: '/contacts', label: 'Contacts', icon: 'bi-people' },
  { to: '/chat', label: 'Chat', icon: 'bi-chat-dots', counter: 'chat' },
  { to: '/notifications', label: 'Notifications', icon: 'bi-bell', counter: 'notifications' },
  { to: '/profile', label: 'Profile', icon: 'bi-person-circle' },
];

export default function NavMenu({ onNavigate }) {
  const { chatUnread, notificationUnread } = useRealtime();
  const counters = { chat: chatUnread, notifications: notificationUnread };

  return (
    <ul className="nav nav-pills flex-column gap-1">
      {LINKS.map((link) => (
        <li className="nav-item" key={link.to}>
          <NavLink
            to={link.to}
            end={link.end ?? false}
            className="nav-link d-flex align-items-center"
            onClick={onNavigate}
          >
            <i className={`bi ${link.icon} me-2`} />
            <span className="flex-grow-1">{link.label}</span>
            {link.counter && <CountBadge count={counters[link.counter]} />}
          </NavLink>
        </li>
      ))}
    </ul>
  );
}
