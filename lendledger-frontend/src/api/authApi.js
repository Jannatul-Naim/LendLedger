// Calls to /api/auth (public endpoints)
import api from './axios';

export const registerUser = (data) => api.post('/auth/register', data).then((res) => res.data);

export const loginUser = (data) => api.post('/auth/login', data).then((res) => res.data);
