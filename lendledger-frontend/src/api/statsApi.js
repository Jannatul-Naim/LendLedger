// Dashboard statistics (Update 3) - calculated by the Python service, passed on by the backend.
import api from './axios';

export const getDashboard = (months = 6) =>
  api.get('/stats/dashboard', { params: { months } }).then((res) => res.data);
