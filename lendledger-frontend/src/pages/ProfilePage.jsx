// Profile: photo upload, name/phone form, change-password form
// and (Update 2) the browser-notifications switch.
import { useRef, useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { changePassword, updateMe, uploadProfilePhoto } from '../api/userApi';
import ErrorAlert from '../components/ErrorAlert';
import PushToggleCard from '../components/PushToggleCard';
import { fileUrl, formatDate, getErrorMessage, getFieldErrors } from '../utils/format';

function SuccessAlert({ message }) {
  if (!message) return null;
  return (
    <div className="alert alert-success py-2">
      <i className="bi bi-check-circle me-2" />
      {message}
    </div>
  );
}

export default function ProfilePage() {
  const { user, updateUser } = useAuth();
  const fileInput = useRef(null);

  // ----- profile form -----
  const [profile, setProfile] = useState({ fullName: user.fullName, phone: user.phone || '' });
  const [profileErrors, setProfileErrors] = useState({});
  const [profileMsg, setProfileMsg] = useState({ ok: '', error: '' });

  // ----- password form -----
  const EMPTY_PASSWORDS = { currentPassword: '', newPassword: '', confirmNewPassword: '' };
  const [passwords, setPasswords] = useState(EMPTY_PASSWORDS);
  const [passwordErrors, setPasswordErrors] = useState({});
  const [passwordMsg, setPasswordMsg] = useState({ ok: '', error: '' });

  // ----- photo -----
  const [photoError, setPhotoError] = useState('');
  const [uploading, setUploading] = useState(false);

  const saveProfile = async (e) => {
    e.preventDefault();
    setProfileErrors({});
    setProfileMsg({ ok: '', error: '' });
    try {
      updateUser(await updateMe(profile));
      setProfileMsg({ ok: 'Profile updated', error: '' });
    } catch (err) {
      setProfileErrors(getFieldErrors(err));
      setProfileMsg({ ok: '', error: getErrorMessage(err) });
    }
  };

  const savePassword = async (e) => {
    e.preventDefault();
    setPasswordErrors({});
    setPasswordMsg({ ok: '', error: '' });
    if (passwords.newPassword !== passwords.confirmNewPassword) {
      setPasswordErrors({ confirmNewPassword: 'Passwords do not match' });
      return;
    }
    try {
      const res = await changePassword(passwords);
      setPasswords(EMPTY_PASSWORDS);
      setPasswordMsg({ ok: res.message, error: '' });
    } catch (err) {
      setPasswordErrors(getFieldErrors(err));
      setPasswordMsg({ ok: '', error: getErrorMessage(err) });
    }
  };

  const handlePhoto = async (e) => {
    const file = e.target.files[0];
    e.target.value = '';
    if (!file) return;
    setPhotoError('');
    setUploading(true);
    try {
      updateUser(await uploadProfilePhoto(file));
    } catch (err) {
      setPhotoError(getErrorMessage(err));
    } finally {
      setUploading(false);
    }
  };

  const pwInput = (name, label) => (
    <div className="mb-3">
      <label className="form-label" htmlFor={name}>{label}</label>
      <input id={name} name={name} type="password" autoComplete={name === 'currentPassword' ? 'current-password' : 'new-password'}
             className={`form-control ${passwordErrors[name] ? 'is-invalid' : ''}`}
             value={passwords[name]} onChange={(e) => setPasswords({ ...passwords, [name]: e.target.value })} />
      <div className="invalid-feedback">{passwordErrors[name]}</div>
    </div>
  );

  return (
    <>
      <h1 className="h3 mb-3">My profile</h1>
      <div className="row g-3">
        {/* ---------- Photo card ---------- */}
        <div className="col-lg-4">
          <div className="card shadow-sm border-0 text-center">
            <div className="card-body">
              <div className="d-flex justify-content-center mb-3">
                {user.profilePhotoUrl ? (
                  <img src={fileUrl(user.profilePhotoUrl)} alt="Profile" className="avatar" />
                ) : (
                  <div className="avatar-placeholder"><i className="bi bi-person" /></div>
                )}
              </div>
              <div className="fw-semibold">{user.fullName}</div>
              <div className="small text-muted text-break">{user.email}</div>
              <div className="mt-1">
                <span className={`badge ${user.role === 'ADMIN' ? 'text-bg-danger' : 'text-bg-secondary'}`}>{user.role}</span>
              </div>
              <div className="small text-muted mt-2">Member since {formatDate(user.createdAt)}</div>

              <input ref={fileInput} type="file" accept="image/jpeg,image/png,image/gif,image/webp" hidden onChange={handlePhoto} />
              <button type="button" className="btn btn-outline-primary btn-sm mt-3" disabled={uploading}
                      onClick={() => fileInput.current.click()}>
                {uploading ? <span className="spinner-border spinner-border-sm me-2" /> : <i className="bi bi-camera me-1" />}
                Change photo
              </button>
              <div className="mt-2"><ErrorAlert message={photoError} /></div>
            </div>
          </div>
          <div className="mt-3">
            <PushToggleCard />
          </div>
        </div>

        <div className="col-lg-8">
          {/* ---------- Profile form ---------- */}
          <form className="card shadow-sm border-0 mb-3" onSubmit={saveProfile} noValidate>
            <div className="card-header bg-white fw-semibold">Personal information</div>
            <div className="card-body">
              <SuccessAlert message={profileMsg.ok} />
              <ErrorAlert message={profileMsg.error} />
              <div className="mb-3">
                <label className="form-label" htmlFor="fullName">Full name</label>
                <input id="fullName" className={`form-control ${profileErrors.fullName ? 'is-invalid' : ''}`}
                       value={profile.fullName} maxLength={100}
                       onChange={(e) => setProfile({ ...profile, fullName: e.target.value })} />
                <div className="invalid-feedback">{profileErrors.fullName}</div>
              </div>
              <div className="mb-3">
                <label className="form-label" htmlFor="phone">Phone</label>
                <input id="phone" type="tel" className={`form-control ${profileErrors.phone ? 'is-invalid' : ''}`}
                       value={profile.phone} placeholder="01XXXXXXXXX"
                       onChange={(e) => setProfile({ ...profile, phone: e.target.value })} />
                <div className="invalid-feedback">{profileErrors.phone}</div>
              </div>
              <div className="mb-3">
                <label className="form-label" htmlFor="email">Email (login name - cannot be changed)</label>
                <input id="email" className="form-control" value={user.email} disabled />
              </div>
              <button type="submit" className="btn btn-primary">Save profile</button>
            </div>
          </form>

          {/* ---------- Password form ---------- */}
          <form className="card shadow-sm border-0" onSubmit={savePassword} noValidate>
            <div className="card-header bg-white fw-semibold">Change password</div>
            <div className="card-body">
              <SuccessAlert message={passwordMsg.ok} />
              <ErrorAlert message={passwordMsg.error} />
              {pwInput('currentPassword', 'Current password')}
              {pwInput('newPassword', 'New password (min. 6 characters)')}
              {pwInput('confirmNewPassword', 'Confirm new password')}
              <button type="submit" className="btn btn-outline-primary">Change password</button>
            </div>
          </form>
        </div>
      </div>
    </>
  );
}
