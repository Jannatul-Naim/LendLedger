// Calls to /api/notifications (the bell icon)
import api from './axios';

export const getNotifications = (page = 0, size = 20) =>
  api.get('/notifications', { params: { page, size } }).then((res) => res.data);

export const getUnreadNotificationCount = () =>
  api.get('/notifications/unread-count').then((res) => res.data.count);

export const markNotificationRead = (id) => api.put(`/notifications/${id}/read`).then((res) => res.data);

export const markAllNotificationsRead = () => api.put('/notifications/read-all').then((res) => res.data);
