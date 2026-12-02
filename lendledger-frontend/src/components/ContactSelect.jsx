// Drop-down of the user's contacts, used by the Add Money / Add Item forms and the filters.
import { useEffect, useState } from 'react';
import { getContacts } from '../api/contactApi';

export default function ContactSelect({ value, onChange, isInvalid, placeholder = 'Choose a contact...', id, name }) {
  const [contacts, setContacts] = useState([]);

  useEffect(() => {
    getContacts().then(setContacts).catch(() => setContacts([]));
  }, []);

  return (
    <select
      id={id}
      name={name}
      className={`form-select ${isInvalid ? 'is-invalid' : ''}`}
      value={value}
      onChange={onChange}
    >
      <option value="">{placeholder}</option>
      {contacts.map((c) => (
        <option key={c.id} value={c.id}>
          {c.name}
          {c.phone ? ` (${c.phone})` : ''}
        </option>
      ))}
    </select>
  );
}
