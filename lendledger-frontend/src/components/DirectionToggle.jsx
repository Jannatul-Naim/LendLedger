// Two big buttons: "I lent" / "I borrowed" (Bootstrap radio button group).
import { Fragment } from 'react';
import { DIRECTIONS } from '../utils/constants';

export default function DirectionToggle({ value, onChange }) {
  return (
    <div className="btn-group w-100 mb-3" role="group" aria-label="Direction">
      {Object.entries(DIRECTIONS).map(([key, info]) => (
        <Fragment key={key}>
          <input type="radio" className="btn-check" name="direction" id={`dir-${key}`} autoComplete="off"
                 checked={value === key} onChange={() => onChange(key)} />
          <label className={`btn btn-outline-${info.color}`} htmlFor={`dir-${key}`}>
            <i className={`bi ${info.icon} me-1`} />
            {info.verb}
          </label>
        </Fragment>
      ))}
    </div>
  );
}
