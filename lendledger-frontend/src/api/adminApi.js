// Admin-only calls (Update 3). The backend answers 403 for normal users.
import api from './axios';

export const getAdminOverview = () => api.get('/admin/overview').then((res) => res.data);

/** params = { q, page, size } */
export const getAdminUsers = (params) => api.get('/admin/users', { params }).then((res) => res.data);
