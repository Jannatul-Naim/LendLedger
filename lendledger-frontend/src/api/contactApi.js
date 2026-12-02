// Calls to /api/contacts
import api from './axios';

export const getContacts = (search) =>
  api.get('/contacts', { params: { search: search || undefined } }).then((res) => res.data);

export const getContact = (id) => api.get(`/contacts/${id}`).then((res) => res.data);

export const createContact = (data) => api.post('/contacts', data).then((res) => res.data);

export const updateContact = (id, data) => api.put(`/contacts/${id}`, data).then((res) => res.data);

export const deleteContact = (id) => api.delete(`/contacts/${id}`);
