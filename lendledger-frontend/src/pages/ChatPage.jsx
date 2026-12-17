// Chat with linked contacts.
//   /chat          -> list of people you can chat with
//   /chat/:userId  -> the conversation with one person
// PC: list on the left, conversation on the right. Phone: one of the two at a time.
//
// Messages are SENT with a normal REST call and ARRIVE live over the WebSocket
// (RealtimeContext -> useRealtimeEvent('chat')), for both people.
import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { getConversations, getMessages, markChatRead, sendMessage } from '../api/chatApi';
import CountBadge from '../components/CountBadge';
import ErrorAlert from '../components/ErrorAlert';
import Loading from '../components/Loading';
import { useAuth } from '../context/AuthContext';
import { useRealtime, useRealtimeEvent } from '../context/RealtimeContext';
import { fileUrl, getErrorMessage } from '../utils/format';

const PAGE_SIZE = 30;

function Avatar({ person }) {
  return person?.profilePhotoUrl ? (
    <img src={fileUrl(person.profilePhotoUrl)} alt="" className="chat-avatar" />
  ) : (
    <div className="chat-avatar bg-primary-subtle text-primary d-flex align-items-center justify-content-center fw-semibold">
      {person?.fullName?.charAt(0) || '?'}
    </div>
  );
}

function formatTime(isoDateTime) {
  if (!isoDateTime) return '';
  const date = new Date(isoDateTime);
  const today = new Date().toDateString() === date.toDateString();
  return today
    ? date.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' })
    : date.toLocaleString('en-GB', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' });
}

/** Add messages to a list without duplicates, keeping it sorted oldest -> newest. */
function mergeMessages(list, extra) {
  const byId = new Map(list.map((m) => [m.id, m]));
  extra.forEach((m) => byId.set(m.id, m));
  return [...byId.values()].sort((a, b) => a.id - b.id);
}

export default function ChatPage() {
  const { userId } = useParams();
  const partnerId = userId ? Number(userId) : null;
  const { user } = useAuth();
  const { setActiveChat, refreshCounts } = useRealtime();

  const [conversations, setConversations] = useState(null);
  const [messages, setMessages] = useState([]);
  const [nextPage, setNextPage] = useState(null); // page number of older messages, or null
  const [loadingMessages, setLoadingMessages] = useState(false);
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  const scrollBox = useRef(null);
  const stickToBottom = useRef(true);

  const loadConversations = useCallback(() => {
    getConversations()
      .then(setConversations)
      .catch((err) => setError(getErrorMessage(err)));
  }, []);

  useEffect(loadConversations, [loadConversations]);

  // ---------- open a conversation ----------
  useEffect(() => {
    setMessages([]);
    setNextPage(null);
    setError('');
    setActiveChat(partnerId); // RealtimeContext: no toast / counter for this chat while it is open
    if (!partnerId) return undefined;

    setLoadingMessages(true);
    stickToBottom.current = true;
    getMessages(partnerId, 0, PAGE_SIZE)
      .then((page) => {
        setMessages(mergeMessages([], page.content));
        setNextPage(page.last ? null : 1);
        return markChatRead(partnerId);
      })
      .then(() => {
        refreshCounts();
        loadConversations();
      })
      .catch((err) => setError(getErrorMessage(err)))
      .finally(() => setLoadingMessages(false));

    return () => setActiveChat(null);
  }, [partnerId, setActiveChat, refreshCounts, loadConversations]);

  // keep the newest message in view
  useEffect(() => {
    if (stickToBottom.current && scrollBox.current) {
      scrollBox.current.scrollTop = scrollBox.current.scrollHeight;
    }
  }, [messages]);

  // ---------- live messages ----------
  useRealtimeEvent('chat', (message) => {
    const withPartner = message.senderId === partnerId || message.recipientId === partnerId;
    if (withPartner) {
      stickToBottom.current = true;
      setMessages((list) => mergeMessages(list, [message]));
      if (message.senderId === partnerId) markChatRead(partnerId).catch(() => {});
    }
    loadConversations(); // update "last message" and the unread counters in the list
  });

  const loadOlder = async () => {
    stickToBottom.current = false;
    try {
      const page = await getMessages(partnerId, nextPage, PAGE_SIZE);
      setMessages((list) => mergeMessages(list, page.content));
      setNextPage(page.last ? null : nextPage + 1);
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  const handleSend = async (e) => {
    e.preventDefault();
    const content = text.trim();
    if (!content) return;
    setSending(true);
    setError('');
    try {
      const saved = await sendMessage(partnerId, content);
      stickToBottom.current = true;
      setMessages((list) => mergeMessages(list, [saved]));
      setText('');
      loadConversations();
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSending(false);
    }
  };

  const partner = conversations?.find((c) => c.userId === partnerId);

  return (
    <>
      <h1 className="h3 mb-3">Chat</h1>

      <div className="card chat-card shadow-sm border-0 overflow-hidden">
        <div className="row g-0 h-100">
          {/* ---------- conversation list ---------- */}
          <div className={`col-md-4 border-end h-100 overflow-auto ${partnerId ? 'd-none d-md-block' : ''}`}>
            {conversations === null ? (
              <Loading />
            ) : conversations.length === 0 ? (
              <div className="text-center text-muted p-4 small">
                <i className="bi bi-chat-square-dots fs-1 d-block mb-2" />
                You can chat with contacts who are registered LendLedger users.
                Add them with the same phone or email they used to sign up.
              </div>
            ) : (
              <div className="list-group list-group-flush">
                {conversations.map((c) => (
                  <Link
                    key={c.userId}
                    to={`/chat/${c.userId}`}
                    className={`list-group-item list-group-item-action d-flex gap-2 align-items-center py-3 ${c.userId === partnerId ? 'active' : ''}`}
                  >
                    <Avatar person={c} />
                    <div className="flex-grow-1" style={{ minWidth: 0 }}>
                      <div className="d-flex justify-content-between gap-2">
                        <span className="fw-semibold text-truncate">{c.fullName}</span>
                        <span className="small opacity-75 text-nowrap">{formatTime(c.lastMessageAt)}</span>
                      </div>
                      <div className="d-flex justify-content-between gap-2">
                        <span className="small opacity-75 text-truncate">
                          {c.lastMessage ? `${c.lastMessageMine ? 'You: ' : ''}${c.lastMessage}` : 'Say hello 👋'}
                        </span>
                        <CountBadge count={c.unreadCount} />
                      </div>
                    </div>
                  </Link>
                ))}
              </div>
            )}
          </div>

          {/* ---------- one conversation ---------- */}
          <div className={`col-md-8 h-100 flex-column ${partnerId ? 'd-flex' : 'd-none d-md-flex'}`}>
            {!partnerId ? (
              <div className="m-auto text-center text-muted p-4">
                <i className="bi bi-chat-dots fs-1 d-block mb-2" />
                Choose a person to start chatting.
              </div>
            ) : (
              <>
                <div className="d-flex align-items-center gap-2 p-2 border-bottom bg-white">
                  <Link to="/chat" className="btn btn-sm btn-light d-md-none" aria-label="Back to the list">
                    <i className="bi bi-arrow-left" />
                  </Link>
                  <Avatar person={partner} />
                  <span className="fw-semibold text-truncate">{partner?.fullName || 'Chat'}</span>
                </div>

                <div ref={scrollBox} className="chat-messages flex-grow-1 p-3">
                  {nextPage !== null && (
                    <div className="text-center mb-3">
                      <button type="button" className="btn btn-sm btn-outline-secondary" onClick={loadOlder}>
                        Load older messages
                      </button>
                    </div>
                  )}
                  {loadingMessages && <Loading />}
                  {!loadingMessages && messages.length === 0 && !error && (
                    <div className="text-center text-muted small mt-4">No messages yet.</div>
                  )}
                  {messages.map((m) => {
                    const mine = m.senderId === user.id;
                    return (
                      <div key={m.id} className={`d-flex mb-2 ${mine ? 'justify-content-end' : ''}`}>
                        <div className={`chat-bubble ${mine ? 'mine' : 'theirs'}`}>
                          {m.content}
                          <div className={`small mt-1 text-end ${mine ? 'text-white-50' : 'text-muted'}`}>
                            {formatTime(m.createdAt)}
                            {mine && <i className={`bi ${m.read ? 'bi-check2-all' : 'bi-check2'} ms-1`} />}
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </div>

                <div className="border-top bg-white p-2">
                  <ErrorAlert message={error} onClose={() => setError('')} />
                  <form className="d-flex gap-2" onSubmit={handleSend}>
                    <textarea
                      className="form-control"
                      rows="1"
                      maxLength={1000}
                      placeholder="Write a message..."
                      title="Enter = send, Shift+Enter = new line"
                      value={text}
                      onChange={(e) => setText(e.target.value)}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter' && !e.shiftKey) handleSend(e);
                      }}
                      aria-label="Message"
                    />
                    <button type="submit" className="btn btn-primary" disabled={sending || !text.trim()} aria-label="Send">
                      <i className="bi bi-send" />
                    </button>
                  </form>
                </div>
              </>
            )}
          </div>
        </div>
      </div>
    </>
  );
}
