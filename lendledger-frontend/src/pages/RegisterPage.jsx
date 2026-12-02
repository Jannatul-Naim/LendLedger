// Registration form. The backend validates everything again; its field errors are shown under each input.
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import ErrorAlert from '../components/ErrorAlert';
import { getErrorMessage, getFieldErrors } from '../utils/format';

export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ fullName: '', email: '', phone: '', password: '', confirmPassword: '' });
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setFieldErrors({});

    // Quick check in the browser before calling the server
    if (form.password !== form.confirmPassword) {
      setFieldErrors({ confirmPassword: 'Passwords do not match' });
      return;
    }

    setLoading(true);
    try {
      const { confirmPassword, ...data } = form;
      await register(data);
      navigate('/', { replace: true });
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err, 'Registration failed'));
    } finally {
      setLoading(false);
    }
  };

  const input = (name, label, type = 'text', extra = {}) => (
    <div className="mb-3">
      <label htmlFor={name} className="form-label">{label}</label>
      <input
        id={name}
        name={name}
        type={type}
        className={`form-control ${fieldErrors[name] ? 'is-invalid' : ''}`}
        value={form[name]}
        onChange={handleChange}
        {...extra}
      />
      <div className="invalid-feedback">{fieldErrors[name]}</div>
    </div>
  );

  return (
    <div className="auth-wrapper d-flex align-items-center justify-content-center p-3">
      <div className="card shadow-lg auth-card">
        <div className="card-body p-4">
          <div className="text-center mb-4">
            <i className="bi bi-person-plus-fill text-primary display-5" />
            <h1 className="h4 mt-2 mb-0">Create your account</h1>
          </div>

          <ErrorAlert message={error} />

          <form onSubmit={handleSubmit} noValidate>
            {input('fullName', 'Full name *', 'text', { autoFocus: true, maxLength: 100 })}
            {input('email', 'Email *', 'email')}
            {input('phone', 'Phone (optional)', 'tel', { placeholder: '01XXXXXXXXX' })}
            {input('password', 'Password * (min. 6 characters)', 'password')}
            {input('confirmPassword', 'Confirm password *', 'password')}
            <button type="submit" className="btn btn-primary w-100" disabled={loading}>
              {loading && <span className="spinner-border spinner-border-sm me-2" />}
              Register
            </button>
          </form>

          <p className="text-center mt-3 mb-0 small">
            Already registered? <Link to="/login">Log in</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
