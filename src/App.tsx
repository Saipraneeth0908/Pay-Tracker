import { useState, useMemo } from 'react';
import {
  Clock, DollarSign, Plus, Trash2, ChevronDown, ChevronUp,
  BarChart2, CreditCard, Settings, X, Check, AlertCircle
} from 'lucide-react';

// ─── Types ────────────────────────────────────────────────────────────────────

interface WorkEntry {
  id: string;
  date: string;
  startTime: string;
  endTime: string;
  rate: 'standard' | 'alone';
  notes: string;
  expenses: number;
}

interface Payment {
  id: string;
  date: string;
  amount: number;
  note: string;
}

interface Settings {
  standardRate: number;
  aloneRate: number;
  overtimeAfter: number;
  overtimeMultiplier: number;
  rounding: 'exact' | 'two' | 'quarter';
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

function parseHours(start: string, end: string, rounding: Settings['rounding']): number {
  const toMins = (t: string) => {
    const [h, m] = t.split(':').map(Number);
    return h * 60 + m;
  };
  let diff = toMins(end) - toMins(start);
  if (diff < 0) diff += 1440; // overnight
  let hrs = diff / 60;
  if (rounding === 'two') hrs = Math.round(hrs * 100) / 100;
  if (rounding === 'quarter') hrs = Math.round(hrs * 4) / 4;
  return hrs;
}

function calcPay(entry: WorkEntry, settings: Settings, weekHours: number): number {
  const hrs = parseHours(entry.startTime, entry.endTime, settings.rounding);
  const rate = entry.rate === 'alone' ? settings.aloneRate : settings.standardRate;
  const regularHrs = Math.max(0, Math.min(hrs, Math.max(0, settings.overtimeAfter - weekHours)));
  const otHrs = Math.max(0, hrs - regularHrs);
  return regularHrs * rate + otHrs * rate * settings.overtimeMultiplier + entry.expenses;
}

function fmt(n: number) {
  return n.toLocaleString('en-US', { style: 'currency', currency: 'USD' });
}

function uid() {
  return Math.random().toString(36).slice(2, 10);
}

// ─── Modal ────────────────────────────────────────────────────────────────────

function Modal({ title, onClose, children }: { title: string; onClose: () => void; children: React.ReactNode }) {
  return (
    <div style={{
      position: 'fixed', inset: 0, background: 'rgba(0,0,0,0.7)',
      display: 'flex', alignItems: 'center', justifyContent: 'center',
      zIndex: 100, padding: '16px'
    }}>
      <div style={{
        background: 'var(--surface)', borderRadius: 16, width: '100%', maxWidth: 480,
        border: '1px solid var(--border)', overflow: 'hidden'
      }}>
        <div style={{
          display: 'flex', alignItems: 'center', justifyContent: 'space-between',
          padding: '20px 24px', borderBottom: '1px solid var(--border)'
        }}>
          <h2 style={{ fontSize: 18 }}>{title}</h2>
          <button onClick={onClose} style={{
            background: 'var(--surface2)', color: 'var(--muted)', borderRadius: 8,
            padding: '6px', display: 'flex', alignItems: 'center'
          }}>
            <X size={16} />
          </button>
        </div>
        <div style={{ padding: '24px' }}>{children}</div>
      </div>
    </div>
  );
}

// ─── Field ────────────────────────────────────────────────────────────────────

function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div style={{ marginBottom: 16 }}>
      <label style={{ display: 'block', color: 'var(--muted)', marginBottom: 6, fontSize: 12, fontWeight: 500, textTransform: 'uppercase', letterSpacing: '0.05em' }}>{label}</label>
      {children}
    </div>
  );
}

const inputStyle: React.CSSProperties = {
  width: '100%', background: 'var(--surface2)', border: '1px solid var(--border)',
  borderRadius: 8, padding: '10px 12px', color: 'var(--text)', fontSize: 14,
};

// ─── App ──────────────────────────────────────────────────────────────────────

const TABS = ['dashboard', 'entries', 'payments', 'settings'] as const;
type Tab = typeof TABS[number];

const defaultSettings: Settings = {
  standardRate: 11,
  aloneRate: 15,
  overtimeAfter: 40,
  overtimeMultiplier: 1.5,
  rounding: 'two',
};

export default function App() {
  const [tab, setTab] = useState<Tab>('dashboard');
  const [entries, setEntries] = useState<WorkEntry[]>([
    { id: uid(), date: '2025-06-09', startTime: '09:00', endTime: '17:00', rate: 'standard', notes: 'Regular shift', expenses: 0 },
    { id: uid(), date: '2025-06-10', startTime: '08:00', endTime: '18:00', rate: 'alone', notes: 'Solo shift', expenses: 5 },
    { id: uid(), date: '2025-06-11', startTime: '10:00', endTime: '16:00', rate: 'standard', notes: '', expenses: 0 },
  ]);
  const [payments, setPayments] = useState<Payment[]>([
    { id: uid(), date: '2025-06-10', amount: 88, note: 'Partial payment' },
  ]);
  const [settings, setSettings] = useState<Settings>(defaultSettings);
  const [showAddEntry, setShowAddEntry] = useState(false);
  const [showAddPayment, setShowAddPayment] = useState(false);
  const [expandedEntry, setExpandedEntry] = useState<string | null>(null);

  // ── Derived ──

  const totalHours = useMemo(() => entries.reduce((sum, e) =>
    sum + parseHours(e.startTime, e.endTime, settings.rounding), 0), [entries, settings]);

  const totalGross = useMemo(() => {
    let weekHours = 0;
    return entries.reduce((sum, e) => {
      const pay = calcPay(e, settings, weekHours);
      weekHours += parseHours(e.startTime, e.endTime, settings.rounding);
      return sum + pay;
    }, 0);
  }, [entries, settings]);

  const totalPaid = useMemo(() => payments.reduce((s, p) => s + p.amount, 0), [payments]);
  const totalExpenses = useMemo(() => entries.reduce((s, e) => s + e.expenses, 0), [entries]);
  const remaining = totalGross - totalPaid;

  // ── Add Entry ──

  const [newEntry, setNewEntry] = useState<Omit<WorkEntry, 'id'>>({
    date: new Date().toISOString().slice(0, 10),
    startTime: '09:00', endTime: '17:00',
    rate: 'standard', notes: '', expenses: 0
  });

  const handleAddEntry = () => {
    setEntries(prev => [...prev, { ...newEntry, id: uid() }]);
    setShowAddEntry(false);
    setNewEntry({ date: new Date().toISOString().slice(0, 10), startTime: '09:00', endTime: '17:00', rate: 'standard', notes: '', expenses: 0 });
  };

  // ── Add Payment ──

  const [newPayment, setNewPayment] = useState({ date: new Date().toISOString().slice(0, 10), amount: '', note: '' });

  const handleAddPayment = () => {
    if (!newPayment.amount) return;
    setPayments(prev => [...prev, { ...newPayment, amount: parseFloat(newPayment.amount), id: uid() }]);
    setShowAddPayment(false);
    setNewPayment({ date: new Date().toISOString().slice(0, 10), amount: '', note: '' });
  };

  // ─── Render ──────────────────────────────────────────────────────────────

  return (
    <div style={{ maxWidth: 720, margin: '0 auto', padding: '0 0 80px 0' }}>

      {/* Header */}
      <div style={{
        padding: '24px 24px 0', display: 'flex', alignItems: 'center',
        justifyContent: 'space-between'
      }}>
        <div>
          <h1 style={{ fontSize: 22, fontWeight: 700, color: 'var(--text)' }}>
            <span style={{ color: 'var(--accent)' }}>Pay</span>Track
          </h1>
          <p style={{ color: 'var(--muted)', fontSize: 12, marginTop: 2 }}>Work hours & pay tracker</p>
        </div>
        <div style={{
          background: remaining > 0 ? 'rgba(124,106,247,0.15)' : 'rgba(79,209,176,0.15)',
          border: `1px solid ${remaining > 0 ? 'var(--accent)' : 'var(--green)'}`,
          borderRadius: 10, padding: '8px 14px', textAlign: 'right'
        }}>
          <div style={{ fontSize: 11, color: 'var(--muted)', marginBottom: 2 }}>Outstanding</div>
          <div style={{ fontWeight: 700, fontSize: 18, color: remaining > 0 ? 'var(--accent)' : 'var(--green)' }}>
            {fmt(remaining)}
          </div>
        </div>
      </div>

      {/* Tabs */}
      <div style={{
        display: 'flex', gap: 4, padding: '20px 24px 0',
        borderBottom: '1px solid var(--border)', marginBottom: 24
      }}>
        {TABS.map(t => (
          <button key={t} onClick={() => setTab(t)} style={{
            padding: '8px 16px', borderRadius: '8px 8px 0 0',
            background: tab === t ? 'var(--surface)' : 'transparent',
            color: tab === t ? 'var(--text)' : 'var(--muted)',
            fontWeight: tab === t ? 600 : 400,
            borderBottom: tab === t ? '2px solid var(--accent)' : '2px solid transparent',
            fontSize: 13, textTransform: 'capitalize',
            transition: 'all 0.15s',
          }}>
            {t}
          </button>
        ))}
      </div>

      <div style={{ padding: '0 24px' }}>

        {/* ── Dashboard ── */}
        {tab === 'dashboard' && (
          <div>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12, marginBottom: 20 }}>
              {[
                { label: 'Total Gross', value: fmt(totalGross), icon: <DollarSign size={16} />, color: 'var(--accent)' },
                { label: 'Total Hours', value: `${totalHours.toFixed(2)}h`, icon: <Clock size={16} />, color: 'var(--accent2)' },
                { label: 'Paid', value: fmt(totalPaid), icon: <Check size={16} />, color: 'var(--green)' },
                { label: 'Expenses', value: fmt(totalExpenses), icon: <CreditCard size={16} />, color: 'var(--yellow)' },
              ].map(card => (
                <div key={card.label} style={{
                  background: 'var(--surface)', borderRadius: 12, padding: '16px',
                  border: '1px solid var(--border)'
                }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: card.color, marginBottom: 8 }}>
                    {card.icon}
                    <span style={{ fontSize: 11, color: 'var(--muted)', textTransform: 'uppercase', letterSpacing: '0.05em' }}>{card.label}</span>
                  </div>
                  <div style={{ fontSize: 22, fontWeight: 700 }}>{card.value}</div>
                </div>
              ))}
            </div>

            {/* Pay progress */}
            <div style={{ background: 'var(--surface)', borderRadius: 12, padding: 20, border: '1px solid var(--border)', marginBottom: 20 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 12 }}>
                <span style={{ fontWeight: 600 }}>Pay Progress</span>
                <span style={{ color: 'var(--muted)', fontSize: 12 }}>
                  {totalGross > 0 ? Math.round((totalPaid / totalGross) * 100) : 0}% paid
                </span>
              </div>
              <div style={{ background: 'var(--surface2)', borderRadius: 99, height: 8, overflow: 'hidden' }}>
                <div style={{
                  background: 'linear-gradient(90deg, var(--accent), var(--accent2))',
                  height: '100%', borderRadius: 99,
                  width: `${totalGross > 0 ? Math.min(100, (totalPaid / totalGross) * 100) : 0}%`,
                  transition: 'width 0.3s ease'
                }} />
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 8, fontSize: 12, color: 'var(--muted)' }}>
                <span>Paid: {fmt(totalPaid)}</span>
                <span>Remaining: {fmt(remaining)}</span>
              </div>
            </div>

            {/* Recent entries */}
            <div style={{ background: 'var(--surface)', borderRadius: 12, padding: 20, border: '1px solid var(--border)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
                <span style={{ fontWeight: 600 }}>Recent Entries</span>
                <button onClick={() => { setTab('entries'); setShowAddEntry(true); }} style={{
                  background: 'var(--accent)', color: '#fff', borderRadius: 8,
                  padding: '6px 12px', fontSize: 12, fontWeight: 600, display: 'flex', alignItems: 'center', gap: 4
                }}>
                  <Plus size={12} /> Add
                </button>
              </div>
              {entries.slice(-3).reverse().map(e => (
                <div key={e.id} style={{
                  display: 'flex', justifyContent: 'space-between', alignItems: 'center',
                  padding: '10px 0', borderBottom: '1px solid var(--border)'
                }}>
                  <div>
                    <div style={{ fontWeight: 500 }}>{e.date}</div>
                    <div style={{ fontSize: 12, color: 'var(--muted)' }}>
                      {e.startTime}–{e.endTime} · {e.rate === 'alone' ? 'Alone' : 'Standard'}
                    </div>
                  </div>
                  <div style={{ fontWeight: 600, color: 'var(--accent)' }}>
                    {fmt(calcPay(e, settings, 0))}
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* ── Entries ── */}
        {tab === 'entries' && (
          <div>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
              <h2 style={{ fontSize: 16, fontWeight: 600 }}>Work Entries</h2>
              <button onClick={() => setShowAddEntry(true)} style={{
                background: 'var(--accent)', color: '#fff', borderRadius: 8,
                padding: '8px 16px', fontWeight: 600, fontSize: 13, display: 'flex', alignItems: 'center', gap: 6
              }}>
                <Plus size={14} /> Add Entry
              </button>
            </div>

            {entries.length === 0 && (
              <div style={{ textAlign: 'center', padding: '60px 0', color: 'var(--muted)' }}>
                <Clock size={40} style={{ marginBottom: 12, opacity: 0.3 }} />
                <p>No entries yet. Add your first work entry.</p>
              </div>
            )}

            {[...entries].reverse().map(e => {
              const hrs = parseHours(e.startTime, e.endTime, settings.rounding);
              const pay = calcPay(e, settings, 0);
              const expanded = expandedEntry === e.id;
              return (
                <div key={e.id} style={{
                  background: 'var(--surface)', borderRadius: 12, marginBottom: 10,
                  border: '1px solid var(--border)', overflow: 'hidden'
                }}>
                  <div
                    onClick={() => setExpandedEntry(expanded ? null : e.id)}
                    style={{
                      display: 'flex', alignItems: 'center', justifyContent: 'space-between',
                      padding: '14px 16px', cursor: 'pointer'
                    }}
                  >
                    <div>
                      <div style={{ fontWeight: 600 }}>{e.date}</div>
                      <div style={{ fontSize: 12, color: 'var(--muted)', marginTop: 2 }}>
                        {e.startTime} – {e.endTime} · {hrs.toFixed(2)}h · {e.rate === 'alone' ? 'Alone ($' + settings.aloneRate + '/h)' : 'Standard ($' + settings.standardRate + '/h)'}
                      </div>
                    </div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                      <span style={{ fontWeight: 700, color: 'var(--accent)', fontSize: 16 }}>{fmt(pay)}</span>
                      {expanded ? <ChevronUp size={14} color="var(--muted)" /> : <ChevronDown size={14} color="var(--muted)" />}
                    </div>
                  </div>

                  {expanded && (
                    <div style={{ padding: '0 16px 16px', borderTop: '1px solid var(--border)' }}>
                      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 10, marginTop: 12, marginBottom: 12 }}>
                        <div style={{ background: 'var(--surface2)', borderRadius: 8, padding: '10px 12px' }}>
                          <div style={{ fontSize: 11, color: 'var(--muted)', marginBottom: 4 }}>Hours</div>
                          <div style={{ fontWeight: 600 }}>{hrs.toFixed(2)}</div>
                        </div>
                        <div style={{ background: 'var(--surface2)', borderRadius: 8, padding: '10px 12px' }}>
                          <div style={{ fontSize: 11, color: 'var(--muted)', marginBottom: 4 }}>Expenses</div>
                          <div style={{ fontWeight: 600 }}>{fmt(e.expenses)}</div>
                        </div>
                        <div style={{ background: 'var(--surface2)', borderRadius: 8, padding: '10px 12px' }}>
                          <div style={{ fontSize: 11, color: 'var(--muted)', marginBottom: 4 }}>Total</div>
                          <div style={{ fontWeight: 600, color: 'var(--accent)' }}>{fmt(pay)}</div>
                        </div>
                      </div>
                      {e.notes && (
                        <div style={{ color: 'var(--muted)', fontSize: 12, marginBottom: 12 }}>
                          <AlertCircle size={12} style={{ display: 'inline', marginRight: 4 }} />
                          {e.notes}
                        </div>
                      )}
                      <button onClick={() => setEntries(prev => prev.filter(x => x.id !== e.id))} style={{
                        background: 'rgba(240,107,107,0.1)', color: 'var(--danger)', borderRadius: 8,
                        padding: '7px 14px', fontSize: 12, fontWeight: 600, display: 'flex', alignItems: 'center', gap: 6,
                        border: '1px solid rgba(240,107,107,0.2)'
                      }}>
                        <Trash2 size={12} /> Delete Entry
                      </button>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        )}

        {/* ── Payments ── */}
        {tab === 'payments' && (
          <div>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
              <h2 style={{ fontSize: 16, fontWeight: 600 }}>Payments</h2>
              <button onClick={() => setShowAddPayment(true)} style={{
                background: 'var(--accent2)', color: '#0f1117', borderRadius: 8,
                padding: '8px 16px', fontWeight: 600, fontSize: 13, display: 'flex', alignItems: 'center', gap: 6
              }}>
                <Plus size={14} /> Record Payment
              </button>
            </div>

            {/* Summary */}
            <div style={{
              background: 'var(--surface)', borderRadius: 12, padding: 20,
              border: '1px solid var(--border)', marginBottom: 16,
              display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 12
            }}>
              {[
                { label: 'Gross Due', value: fmt(totalGross), color: 'var(--text)' },
                { label: 'Total Paid', value: fmt(totalPaid), color: 'var(--green)' },
                { label: 'Remaining', value: fmt(remaining), color: remaining > 0 ? 'var(--accent)' : 'var(--green)' },
              ].map(s => (
                <div key={s.label} style={{ textAlign: 'center' }}>
                  <div style={{ fontSize: 11, color: 'var(--muted)', marginBottom: 6, textTransform: 'uppercase', letterSpacing: '0.05em' }}>{s.label}</div>
                  <div style={{ fontWeight: 700, fontSize: 18, color: s.color }}>{s.value}</div>
                </div>
              ))}
            </div>

            {payments.length === 0 && (
              <div style={{ textAlign: 'center', padding: '60px 0', color: 'var(--muted)' }}>
                <BarChart2 size={40} style={{ marginBottom: 12, opacity: 0.3 }} />
                <p>No payments recorded yet.</p>
              </div>
            )}

            {[...payments].reverse().map(p => (
              <div key={p.id} style={{
                background: 'var(--surface)', borderRadius: 12, padding: '14px 16px',
                border: '1px solid var(--border)', marginBottom: 10,
                display: 'flex', alignItems: 'center', justifyContent: 'space-between'
              }}>
                <div>
                  <div style={{ fontWeight: 600 }}>{p.date}</div>
                  <div style={{ fontSize: 12, color: 'var(--muted)', marginTop: 2 }}>{p.note || 'Payment received'}</div>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  <span style={{ fontWeight: 700, color: 'var(--green)', fontSize: 16 }}>{fmt(p.amount)}</span>
                  <button onClick={() => setPayments(prev => prev.filter(x => x.id !== p.id))} style={{
                    background: 'rgba(240,107,107,0.1)', color: 'var(--danger)', borderRadius: 6,
                    padding: '5px', display: 'flex', border: '1px solid rgba(240,107,107,0.2)'
                  }}>
                    <Trash2 size={12} />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}

        {/* ── Settings ── */}
        {tab === 'settings' && (
          <div>
            <h2 style={{ fontSize: 16, fontWeight: 600, marginBottom: 20 }}>Settings</h2>
            <div style={{ background: 'var(--surface)', borderRadius: 12, padding: 20, border: '1px solid var(--border)', display: 'flex', flexDirection: 'column', gap: 16 }}>
              {([
                ['Standard Rate ($/hr)', 'standardRate'],
                ['Alone Rate ($/hr)', 'aloneRate'],
                ['Overtime After (hrs/week)', 'overtimeAfter'],
                ['Overtime Multiplier', 'overtimeMultiplier'],
              ] as [string, keyof Settings][]).map(([label, key]) => (
                <Field key={key} label={label}>
                  <input
                    type="number"
                    style={inputStyle}
                    value={settings[key] as number}
                    onChange={e => setSettings(prev => ({ ...prev, [key]: parseFloat(e.target.value) || 0 }))}
                    step="0.5"
                  />
                </Field>
              ))}
              <Field label="Hour Rounding">
                <select
                  style={inputStyle}
                  value={settings.rounding}
                  onChange={e => setSettings(prev => ({ ...prev, rounding: e.target.value as Settings['rounding'] }))}
                >
                  <option value="exact">Exact</option>
                  <option value="two">2 Decimal Places</option>
                  <option value="quarter">Quarter Hour (15 min)</option>
                </select>
              </Field>
            </div>
          </div>
        )}
      </div>

      {/* ── Bottom Nav ── */}
      <div style={{
        position: 'fixed', bottom: 0, left: 0, right: 0,
        background: 'var(--surface)', borderTop: '1px solid var(--border)',
        display: 'flex', justifyContent: 'center'
      }}>
        <div style={{ display: 'flex', maxWidth: 720, width: '100%' }}>
          {([
            ['dashboard', <BarChart2 size={18} />],
            ['entries', <Clock size={18} />],
            ['payments', <DollarSign size={18} />],
            ['settings', <Settings size={18} />],
          ] as [Tab, React.ReactNode][]).map(([t, icon]) => (
            <button key={t} onClick={() => setTab(t)} style={{
              flex: 1, padding: '14px 0', display: 'flex', flexDirection: 'column',
              alignItems: 'center', gap: 4, background: 'transparent',
              color: tab === t ? 'var(--accent)' : 'var(--muted)',
              fontSize: 10, textTransform: 'capitalize', fontWeight: tab === t ? 600 : 400,
            }}>
              {icon}
              {t}
            </button>
          ))}
        </div>
      </div>

      {/* ── Add Entry Modal ── */}
      {showAddEntry && (
        <Modal title="Add Work Entry" onClose={() => setShowAddEntry(false)}>
          <Field label="Date">
            <input type="date" style={inputStyle} value={newEntry.date}
              onChange={e => setNewEntry(p => ({ ...p, date: e.target.value }))} />
          </Field>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
            <Field label="Start Time">
              <input type="time" style={inputStyle} value={newEntry.startTime}
                onChange={e => setNewEntry(p => ({ ...p, startTime: e.target.value }))} />
            </Field>
            <Field label="End Time">
              <input type="time" style={inputStyle} value={newEntry.endTime}
                onChange={e => setNewEntry(p => ({ ...p, endTime: e.target.value }))} />
            </Field>
          </div>
          <Field label="Rate Type">
            <select style={inputStyle} value={newEntry.rate}
              onChange={e => setNewEntry(p => ({ ...p, rate: e.target.value as 'standard' | 'alone' }))}>
              <option value="standard">Standard (${settings.standardRate}/hr)</option>
              <option value="alone">Alone (${settings.aloneRate}/hr)</option>
            </select>
          </Field>
          <Field label="Expenses ($)">
            <input type="number" style={inputStyle} value={newEntry.expenses} min={0} step={0.01}
              onChange={e => setNewEntry(p => ({ ...p, expenses: parseFloat(e.target.value) || 0 }))} />
          </Field>
          <Field label="Notes">
            <input type="text" style={inputStyle} value={newEntry.notes} placeholder="Optional"
              onChange={e => setNewEntry(p => ({ ...p, notes: e.target.value }))} />
          </Field>
          <div style={{ display: 'flex', gap: 10, marginTop: 8 }}>
            <button onClick={() => setShowAddEntry(false)} style={{
              flex: 1, padding: '10px', borderRadius: 8, background: 'var(--surface2)',
              color: 'var(--muted)', fontWeight: 600
            }}>Cancel</button>
            <button onClick={handleAddEntry} style={{
              flex: 2, padding: '10px', borderRadius: 8, background: 'var(--accent)',
              color: '#fff', fontWeight: 600
            }}>Save Entry</button>
          </div>
        </Modal>
      )}

      {/* ── Add Payment Modal ── */}
      {showAddPayment && (
        <Modal title="Record Payment" onClose={() => setShowAddPayment(false)}>
          <Field label="Date">
            <input type="date" style={inputStyle} value={newPayment.date}
              onChange={e => setNewPayment(p => ({ ...p, date: e.target.value }))} />
          </Field>
          <Field label="Amount ($)">
            <input type="number" style={inputStyle} value={newPayment.amount} placeholder="0.00"
              onChange={e => setNewPayment(p => ({ ...p, amount: e.target.value }))} />
          </Field>
          <Field label="Note">
            <input type="text" style={inputStyle} value={newPayment.note} placeholder="Optional"
              onChange={e => setNewPayment(p => ({ ...p, note: e.target.value }))} />
          </Field>
          <div style={{ display: 'flex', gap: 10, marginTop: 8 }}>
            <button onClick={() => setShowAddPayment(false)} style={{
              flex: 1, padding: '10px', borderRadius: 8, background: 'var(--surface2)',
              color: 'var(--muted)', fontWeight: 600
            }}>Cancel</button>
            <button onClick={handleAddPayment} style={{
              flex: 2, padding: '10px', borderRadius: 8, background: 'var(--accent2)',
              color: '#0f1117', fontWeight: 600
            }}>Save Payment</button>
          </div>
        </Modal>
      )}
    </div>
  );
}
