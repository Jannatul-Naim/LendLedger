// Calls to /api/users/me (the logged-in user's profile)
import api from './axios';

export const getMe = () => api.get('/users/me').then((res) => res.data);

export const updateMe = (data) => api.put('/users/me', data).then((res) => res.data);

export const changePassword = (data) => api.put('/users/me/password', data).then((res) => res.data);

export const uploadProfilePhoto = (file) => {
  const formData = new FormData();
  formData.append('photo', file);
  return api.post('/users/me/photo', formData).then((res) => res.data);
};
