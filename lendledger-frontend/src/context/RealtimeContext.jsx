// RealtimeContext = the live connection to the backend (WebSocket + STOMP).
//
// - connects when a user is logged in, disconnects on logout
// - the JWT is sent in the STOMP CONNECT frame (checked by StompAuthChannelInterceptor)
// - listens on two private queues:
//     /user/queue/notifications  -> bell counter + toast
//     /user/queue/chat           -> chat counter + toast (unless that chat is open)
// - pages can listen too:  useRealtimeEvent('notification' | 'chat', callback)
import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { API_URL, TOKEN_KEY } from '../api/axios';
import { getUnreadNotificationCount } from '../api/notificationApi';
import { getChatUnreadCount } from '../api/chatApi';
import { syncPushSubscription } from '../utils/push';
import { useAuth } from './AuthContext';

const RealtimeContext = createContext(null);

const TOAST_TIME_MS = 6000;

export function RealtimeProvider({ children }) {
  const { user } = useAuth();
  const navigate = useNavigate();

  const [connected, setConnected] = useState(false);
  const [notificationUnread, setNotificationUnread] = useState(0);
  const [chatUnread, setChatUnread] = useState(0);
  const [toasts, setToasts] = useState([]);

  const listeners = useRef({ notification: new Set(), chat: new Set() });
  const activeChatPartner = useRef(null); // the user id whose chat is open right now

  const refreshCounts = useCallback(() => {
    getUnreadNotificationCount().then(setNotificationUnread).catch(() => {});
    getChatUnreadCount().then(setChatUnread).catch(() => {});
  }, []);

  const showToast = useCallback((toast) => {
    const id = Date.now() + Math.random();
    setToasts((list) => [...list.slice(-3), { ...toast, id }]); // keep at most 4 on screen
    setTimeout(() => setToasts((list) => list.filter((t) => t.id !== id)), TOAST_TIME_MS);
  }, []);

  // ---------- connect / disconnect with the logged-in user ----------
  useEffect(() => {
    if (!user) {
      setNotificationUnread(0);
      setChatUnread(0);
      return undefined;
    }

    refreshCounts();
    syncPushSubscription().catch(() => {});

    const emit = (type, payload) => listeners.current[type].forEach((fn) => fn(payload));

    const client = new Client({
      webSocketFactory: () => new SockJS(`${API_URL}/ws`),
      connectHeaders: { Authorization: `Bearer ${localStorage.getItem(TOKEN_KEY)}` },
      reconnectDelay: 5000, // try again every 5 s if the backend restarts
      onConnect: () => {
        setConnected(true);
        refreshCounts(); // we may have missed something while offline

        client.subscribe('/user/queue/notifications', (frame) => {
          const notification = JSON.parse(frame.body);
          setNotificationUnread((n) => n + 1);
          showToast({ icon: 'bi-bell', title: notification.title, body: notification.message, link: notification.link });
          emit('notification', notification);
        });

        client.subscribe('/user/queue/chat', (frame) => {
          const message = JSON.parse(frame.body);
          const incoming = message.recipientId === user.id;
          if (incoming && activeChatPartner.current !== message.senderId) {
            setChatUnread((n) => n + 1);
            showToast({ icon: 'bi-chat-dots', title: message.senderName, body: message.content, link: `/chat/${message.senderId}` });
          }
          emit('chat', message);
        });
      },
      onWebSocketClose: () => setConnected(false),
    });

    client.activate();
    return () => {
      client.deactivate();
      setConnected(false);
    };
  }, [user?.id]); // reconnect only when a different user logs in

  // ---------- clicks on a browser notification (sent by sw.js) ----------
  useEffect(() => {
    if (!('serviceWorker' in navigator)) return undefined;
    const onMessage = (event) => {
      if (event.data?.type === 'navigate') navigate(event.data.url);
    };
    navigator.serviceWorker.addEventListener('message', onMessage);
    return () => navigator.serviceWorker.removeEventListener('message', onMessage);
  }, [navigate]);

  /** Pages call this to receive live events. Returns an "unsubscribe" function. */
  const addListener = useCallback((type, fn) => {
    listeners.current[type].add(fn);
    return () => listeners.current[type].delete(fn);
  }, []);

  const setActiveChat = useCallback((userId) => {
    activeChatPartner.current = userId;
  }, []);

  const value = {
    connected,
    notificationUnread,
    chatUnread,
    setNotificationUnread,
    refreshCounts,
    addListener,
    setActiveChat,
  };

  return (
    <RealtimeContext.Provider value={value}>
      {children}

      {/* ---------- toasts (bottom-right) ---------- */}
      <div className="toast-container position-fixed bottom-0 end-0 p-3" style={{ zIndex: 1080 }}>
        {toasts.map((t) => (
          <div key={t.id} className="toast show shadow" role="alert" aria-live="polite">
            <div className="toast-header">
              <i className={`bi ${t.icon} text-primary me-2`} />
              <strong className="me-auto text-truncate">{t.title}</strong>
              <button
                type="button"
                className="btn-close"
                aria-label="Close"
                onClick={() => setToasts((list) => list.filter((x) => x.id !== t.id))}
              />
            </div>
            <button
              type="button"
              className="toast-body btn btn-link text-start text-body text-decoration-none w-100"
              onClick={() => {
                setToasts((list) => list.filter((x) => x.id !== t.id));
                if (t.link) navigate(t.link);
              }}
            >
              {t.body}
            </button>
          </div>
        ))}
      </div>
    </RealtimeContext.Provider>
  );
}

export function useRealtime() {
  const context = useContext(RealtimeContext);
  if (!context) {
    throw new Error('useRealtime must be used inside <RealtimeProvider>');
  }
  return context;
}

/** Run {@code callback} for every live 'notification' or 'chat' event while the component is shown. */
export function useRealtimeEvent(type, callback) {
  const { addListener } = useRealtime();
  const latest = useRef(callback);
  latest.current = callback;
  useEffect(() => addListener(type, (payload) => latest.current(payload)), [type, addListener]);
}
