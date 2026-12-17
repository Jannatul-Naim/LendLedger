// Dashboard (Update 3): totals, "lent vs borrowed per month", records per status,
// top people and "due soon". The numbers come from the Python service (pandas) through
// GET /api/stats/dashboard. If that service is not running, a friendly note is shown
// and the rest of the home page still works.
import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { getDashboard } from '../../api/statsApi';
import ChartCanvas from '../ChartCanvas';
import Loading from '../Loading';
import { CHART_COLORS, DIRECTIONS, STATUSES } from '../../utils/constants';
import { formatDate, formatMoney, getErrorMessage } from '../../utils/format';

const RANGES = [3, 6, 12];

/** Shared look of both charts: one y-axis from 0, quiet grid, Taka/count tooltips. */
function chartOptions({ horizontal = false, money = false, legend = false }) {
  const valueAxis = {
    beginAtZero: true,
    grid: { color: CHART_COLORS.grid },
    border: { display: false },
    ticks: {
      color: CHART_COLORS.text,
      precision: 0,
      callback: (v) => (money ? `৳ ${Number(v).toLocaleString('en-US')}` : v),
    },
  };
  const categoryAxis = { grid: { display: false }, ticks: { color: CHART_COLORS.text } };
  return {
    indexAxis: horizontal ? 'y' : 'x',
    interaction: { mode: 'index', intersect: false },
    plugins: {
      legend: { display: legend, position: 'top', align: 'start', labels: { boxWidth: 12, color: '#212529' } },
      tooltip: {
        callbacks: {
          label: (ctx) => {
            const value = horizontal ? ctx.parsed.x : ctx.parsed.y;
            return `${ctx.dataset.label}: ${money ? formatMoney(value) : value}`;
          },
        },
      },
    },
    scales: horizontal ? { x: valueAxis, y: categoryAxis } : { x: categoryAxis, y: valueAxis },
  };
}

const BAR_STYLE = { borderRadius: 4, borderSkipped: 'start', maxBarThickness: 28 };

function StatTile({ icon, label, value, sub, color = 'secondary' }) {
  return (
    <div className="col-6 col-xl-3">
      <div className="card h-100 shadow-sm border-0">
        <div className="card-body">
          <div className="small text-muted d-flex align-items-center gap-1">
            <i className={`bi ${icon} text-${color}`} />
            {label}
          </div>
          <div className="fs-5 fw-semibold mt-1">{value}</div>
          {sub && <div className="small text-muted">{sub}</div>}
        </div>
      </div>
    </div>
  );
}

/** Card with a chart and a "Table" toggle (the same numbers as text, for screen readers and exact values). */
function ChartCard({ title, children, table }) {
  const [showTable, setShowTable] = useState(false);
  return (
    <div className="card shadow-sm border-0 h-100">
      <div className="card-header bg-white d-flex justify-content-between align-items-center">
        <span className="fw-semibold">{title}</span>
        <button type="button" className="btn btn-sm btn-link p-0" onClick={() => setShowTable(!showTable)}>
          <i className={`bi ${showTable ? 'bi-bar-chart' : 'bi-table'} me-1`} />
          {showTable ? 'Chart' : 'Table'}
        </button>
      </div>
      <div className="card-body">{showTable ? table : children}</div>
    </div>
  );
}

export default function DashboardSection() {
  const [months, setMonths] = useState(6);
  const [stats, setStats] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    setError('');
    getDashboard(months)
      .then(setStats)
      .catch((err) => {
        setStats(null);
        setError(getErrorMessage(err));
      });
  }, [months]);

  // memoised so the charts are only redrawn when the numbers change
  const monthly = useMemo(() => stats && {
    labels: stats.monthly.map((m) => m.label),
    datasets: [
      { label: 'Lent', data: stats.monthly.map((m) => m.lent), backgroundColor: CHART_COLORS.lent, ...BAR_STYLE },
      { label: 'Borrowed', data: stats.monthly.map((m) => m.borrowed), backgroundColor: CHART_COLORS.borrowed, ...BAR_STYLE },
    ],
  }, [stats]);

  const statusRows = useMemo(() => (stats ? Object.entries(STATUSES)
    .map(([key, s]) => ({ key, label: s.label, count: stats.statusCounts[key] || 0 })) : []), [stats]);

  const statusData = useMemo(() => stats && {
    labels: statusRows.map((r) => r.label),
    datasets: [{ label: 'Records', data: statusRows.map((r) => r.count), backgroundColor: CHART_COLORS.single, ...BAR_STYLE }],
  }, [stats, statusRows]);

  const monthlyOptions = useMemo(() => chartOptions({ money: true, legend: true }), []);
  const statusOptions = useMemo(() => chartOptions({ horizontal: true }), []);

  if (error) {
    return (
      <div className="alert alert-warning d-flex align-items-start mb-4" role="status">
        <i className="bi bi-bar-chart-line me-2 fs-5" />
        <div>
          <div className="fw-semibold">Statistics are not available right now</div>
          <div className="small">{error}</div>
        </div>
      </div>
    );
  }
  if (!stats) return <Loading />;

  const t = stats.totals;
  return (
    <section className="mb-4" aria-label="Dashboard statistics">
      <div className="row g-3 mb-3">
        <StatTile icon="bi-arrow-up-right-circle" color="success" label="Others owe me" value={formatMoney(t.owedToMe)} />
        <StatTile icon="bi-arrow-down-left-circle" color="danger" label="I owe others" value={formatMoney(t.iOwe)} />
        <StatTile icon="bi-calculator" color="primary" label="Net balance" value={formatMoney(t.net)}
          sub={t.net >= 0 ? 'in your favour' : 'you owe more than you are owed'} />
        <StatTile icon="bi-alarm" color="danger" label="Overdue" value={formatMoney(t.overdueAmount)}
          sub={`${t.overdueCount} record${t.overdueCount === 1 ? '' : 's'}`} />
        <StatTile icon="bi-box-seam" color="warning" label="Items lent out" value={t.itemsLentOut}
          sub={`${t.itemsBorrowed} borrowed by me`} />
        <StatTile icon="bi-journal-check" color="primary" label="Open records" value={t.openRecords}
          sub={`${t.settledRecords} settled`} />
        <StatTile icon="bi-patch-question" color="secondary" label="Pending confirmation" value={t.pendingRecords} />
        <StatTile icon="bi-collection" color="secondary" label="All records"
          value={Object.values(stats.typeCounts).reduce((a, b) => a + b, 0)}
          sub={`${stats.typeCounts.MONEY || 0} money · ${stats.typeCounts.ITEM || 0} items`} />
      </div>

      <div className="row g-3 mb-3">
        <div className="col-lg-8">
          <ChartCard
            title={
              <span className="d-flex align-items-center gap-2 flex-wrap">
                Money lent vs borrowed
                <select className="form-select form-select-sm w-auto" value={months} aria-label="Months"
                  onChange={(e) => setMonths(Number(e.target.value))}>
                  {RANGES.map((m) => <option key={m} value={m}>Last {m} months</option>)}
                </select>
              </span>
            }
            table={
              <div className="table-responsive">
                <table className="table table-sm mb-0">
                  <thead><tr><th>Month</th><th className="text-end">Lent</th><th className="text-end">Borrowed</th></tr></thead>
                  <tbody>
                    {stats.monthly.map((m) => (
                      <tr key={m.month}><td>{m.label}</td><td className="text-end">{formatMoney(m.lent)}</td>
                        <td className="text-end">{formatMoney(m.borrowed)}</td></tr>
                    ))}
                  </tbody>
                </table>
              </div>
            }
          >
            <ChartCanvas data={monthly} options={monthlyOptions} label="Bar chart of money lent and borrowed per month" />
          </ChartCard>
        </div>
        <div className="col-lg-4">
          <ChartCard
            title="Records per status"
            table={
              <table className="table table-sm mb-0">
                <tbody>
                  {statusRows.map((r) => <tr key={r.key}><td>{r.label}</td><td className="text-end">{r.count}</td></tr>)}
                </tbody>
              </table>
            }
          >
            <ChartCanvas data={statusData} options={statusOptions} label="Bar chart of the number of records in each status" />
          </ChartCard>
        </div>
      </div>

      <div className="row g-3">
        <div className="col-lg-6">
          <div className="card shadow-sm border-0 h-100">
            <div className="card-header bg-white fw-semibold">Biggest open balances</div>
            {stats.topPeople.length === 0 ? (
              <div className="card-body text-muted small">No open money records.</div>
            ) : (
              <ul className="list-group list-group-flush">
                {stats.topPeople.map((p) => (
                  <li key={p.name} className="list-group-item d-flex justify-content-between align-items-center">
                    <span>{p.name}</span>
                    <span className="text-end">
                      <span className="fw-semibold">{formatMoney(Math.abs(p.net))}</span>
                      <span className="small text-muted ms-2">{p.net >= 0 ? 'owes you' : 'you owe'}</span>
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
        <div className="col-lg-6">
          <div className="card shadow-sm border-0 h-100">
            <div className="card-header bg-white fw-semibold">Due in the next 7 days</div>
            {stats.dueSoon.length === 0 ? (
              <div className="card-body text-muted small">Nothing is due soon.</div>
            ) : (
              <ul className="list-group list-group-flush">
                {stats.dueSoon.map((d) => (
                  <li key={d.id} className="list-group-item">
                    <Link to={`/transactions/${d.id}`} className="d-flex justify-content-between text-decoration-none text-body">
                      <span>
                        <i className={`bi ${DIRECTIONS[d.direction]?.icon} me-1`} />
                        {d.displayValue} <span className="text-muted small">· {d.personName}</span>
                      </span>
                      <span className="small text-nowrap ms-2">
                        {d.daysLeft === 0 ? 'today' : `in ${d.daysLeft} day${d.daysLeft === 1 ? '' : 's'}`}
                        <span className="text-muted d-none d-sm-inline"> ({formatDate(d.dueDate)})</span>
                      </span>
                    </Link>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      </div>
    </section>
  );
}
