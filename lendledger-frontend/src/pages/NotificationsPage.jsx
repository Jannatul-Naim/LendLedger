// All notifications, newest first. Clicking one marks it read and opens the record.
// New notifications appear at the top live (WebSocket), without reloading.
import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { getNotifications, markAllNotificationsRead, markNotificationRead } from '../api/notificationApi';
import ErrorAlert from '../components/ErrorAlert';
import Loading from '../components/Loading';
import Pagination from '../components/Pagination';
import { useRealtime, useRealtimeEvent } from '../context/RealtimeContext';
import { NOTIFICATION_TYPES } from '../utils/constants';
import { getErrorMessage } from '../utils/format';

const PAGE_SIZE = 15;

/** "2026-12-17T14:56:25" -> "17 Dec, 14:56" */
function formatTime(isoDateTime) {
  return new Date(isoDateTime).toLocaleString('en-GB', {
    day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit',
  });
}

export default function NotificationsPage() {
  const navigate = useNavigate();
  const { notificationUnread, setNotificationUnread, refreshCounts } = useRealtime();
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    getNotifications(page, PAGE_SIZE)
      .then(setData)
      .catch((err) => setError(getErrorMessage(err)));
  }, [page]);

  // live: put new notifications on top of the first page
  useRealtimeEvent('notification', (notification) => {
    if (page !== 0) return;
    setData((current) => current && {
      ...current,
      content: [notification, ...current.content].slice(0, PAGE_SIZE),
      totalElements: current.totalElements + 1,
    });
  });

  const open = async (n) => {
    if (!n.read) {
      try {
        await markNotificationRead(n.id);
        setNotificationUnread((count) => Math.max(0, count - 1));
      } catch {
        // not important - the link still opens
      }
    }
    if (n.link) navigate(n.link);
  };

  const markAll = async () => {
    try {
      await markAllNotificationsRead();
      setData((current) => ({ ...current, content: current.content.map((n) => ({ ...n, read: true })) }));
      refreshCounts();
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  return (
    <div className="mx-auto" style={{ maxWidth: 760 }}>
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <h1 className="h3 mb-0">Notifications</h1>
        <button type="button" className="btn btn-outline-primary btn-sm" onClick={markAll} disabled={!notificationUnread}>
          <i className="bi bi-check2-all me-1" />Mark all as read
        </button>
      </div>

      <ErrorAlert message={error} onClose={() => setError('')} />

      <div className="card shadow-sm border-0">
        {!data ? (
          <Loading />
        ) : data.content.length === 0 ? (
          <div className="text-center text-muted py-5">
            <i className="bi bi-bell-slash fs-1 d-block mb-2" />
            No notifications yet.
          </div>
        ) : (
          <div className="list-group list-group-flush">
            {data.content.map((n) => {
              const type = NOTIFICATION_TYPES[n.type] || { icon: 'bi-bell', color: 'secondary' };
              return (
                <button
                  type="button"
                  key={n.id}
                  className={`list-group-item list-group-item-action d-flex gap-3 py-3 text-start ${n.read ? '' : 'notification-unread'}`}
                  onClick={() => open(n)}
                >
                  <div className={`tx-icon bg-${type.color}-subtle`}>
                    <i className={`bi ${type.icon} text-${type.color}`} />
                  </div>
                  <div className="flex-grow-1" style={{ minWidth: 0 }}>
                    <div className="d-flex justify-content-between gap-2">
                      <span className={n.read ? '' : 'fw-semibold'}>{n.title}</span>
                      <span className="small text-muted text-nowrap">{formatTime(n.createdAt)}</span>
                    </div>
                    <div className="small text-muted text-break">{n.message}</div>
                  </div>
                  {!n.read && <span className="badge rounded-pill text-bg-primary align-self-center">new</span>}
                </button>
              );
            })}
          </div>
        )}
        {data && data.totalPages > 1 && (
          <div className="card-footer bg-white d-flex justify-content-center">
            <Pagination pageData={data} onPageChange={setPage} />
          </div>
        )}
      </div>
    </div>
  );
}
