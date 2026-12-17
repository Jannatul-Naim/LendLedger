// Calls to /api/chats (chat between linked contacts)
import api from './axios';

export const getConversations = () => api.get('/chats').then((res) => res.data);

export const getChatUnreadCount = () => api.get('/chats/unread-count').then((res) => res.data.count);

/** Newest first - the chat page reverses the list for display. */
export const getMessages = (userId, page = 0, size = 30) =>
  api.get(`/chats/${userId}/messages`, { params: { page, size } }).then((res) => res.data);

export const sendMessage = (userId, content) =>
  api.post(`/chats/${userId}/messages`, { content }).then((res) => res.data);

export const markChatRead = (userId) => api.put(`/chats/${userId}/read`).then((res) => res.data);
