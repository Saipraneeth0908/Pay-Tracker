import React, { useState } from 'react';
import { Payment, Settings, WorkEntryWithDetails } from '../types';
import { DateTimeUtils } from '../utils/dateTime';

interface PaymentsViewProps {
  payments: Payment[];
  workEntries: WorkEntryWithDetails[];
  settings: Settings;
  onAddPayment: (
    paymentDate: string,
    startDate: string,
    endDate: string,
    amount: number,
    notes: string
  ) => void;
  onDeletePayment: (id: string) => void;
}

export const PaymentsView: React.FC<PaymentsViewProps> = ({
  payments,
  workEntries,
  settings,
  onAddPayment,
  onDeletePayment,
}) => {
  const currency = settings.defaultCurrencySymbol;

  // 1. Calculations
  let totalGross = 0;
  let totalMisc = 0;

  workEntries.forEach(item => {
    let dayMins = 0;
    item.shifts.forEach(s => {
      const sm = DateTimeUtils.parseTimeToMinutes(s.startTime);
      const em = DateTimeUtils.parseTimeToMinutes(s.endTime);
      dayMins += DateTimeUtils.calculateDurationMinutes(sm, em);
    });

    const decHrs = DateTimeUtils.calculateDecimalHours(dayMins, settings.roundingMethod);
    totalGross += decHrs * item.entry.hourlyRate;
    totalMisc += item.miscellaneous.reduce((acc, curr) => acc + curr.amount, 0);
  });

  const totalDue = totalGross + totalMisc;
  const totalPaid = payments.reduce((acc, curr) => acc + curr.amountPaid, 0);
  const remainingDue = totalDue - totalPaid;

  // 2. Input Fields State
  const [paymentDate, setPaymentDate] = useState(DateTimeUtils.getCurrentDateStr());
  const [startDate, setStartDate] = useState(DateTimeUtils.getCurrentDateStr());
  const [endDate, setEndDate] = useState(DateTimeUtils.getCurrentDateStr());
  const [amountStr, setAmountStr] = useState('');
  const [notes, setNotes] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const amount = parseFloat(amountStr) || 0;
    if (amount <= 0) {
      alert('Amount must be larger than 0!');
      return;
    }

    onAddPayment(paymentDate, startDate, endDate, amount, notes.trim());

    // Reset inputs
    setAmountStr('');
    setNotes('');
  };

  return (
    <div className="space-y-6 pb-20">
      <div>
        <h1 className="text-2xl font-black tracking-tight text-gray-900 font-sans">Payments Tracker</h1>
        <p className="text-xs text-gray-500 font-mono">Record wages and ledger accounts</p>
      </div>

      {/* Financial Ledger Balance Header Block */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-4">
        <span className="text-[10px] font-black tracking-wider text-gray-400 font-mono uppercase block">LEDGER METRICS SUMMARY</span>
        
        <div className="grid grid-cols-2 gap-4">
          <div className="border-r border-gray-100 pr-2">
            <span className="text-xs text-gray-400 font-mono block">Total Accumulated Due</span>
            <span className="text-lg font-extrabold text-blue-700">{DateTimeUtils.formatMoney(totalDue, currency)}</span>
          </div>
          <div className="pl-2">
            <span className="text-xs text-gray-400 font-mono block">Wages Received (Paid)</span>
            <span className="text-lg font-extrabold text-purple-700">{DateTimeUtils.formatMoney(totalPaid, currency)}</span>
          </div>
        </div>

        <hr className="border-gray-200/50" />

        <div className="flex justify-between items-center bg-white/20 p-3 rounded-2xl border border-gray-100/40">
          <div>
            <span className="text-xs text-gray-500 block">Total Remaining Outstanding Due</span>
            <span className="text-2xl font-extrabold text-red-600 tracking-tight">
              {DateTimeUtils.formatMoney(remainingDue, currency)}
            </span>
          </div>
          <span className={`px-2.5 py-1 rounded-xl text-xs font-mono font-black ${
            remainingDue > 0 ? 'bg-red-100 text-red-800' : 'bg-emerald-100 text-emerald-800'
          }`}>
            {remainingDue > 0 ? 'Pending Dues' : 'Wages Settled'}
          </span>
        </div>
      </div>

      {/* Record Payment Form Code */}
      <form onSubmit={handleSubmit} className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-4">
        <span className="text-xs font-black tracking-wider text-gray-400 font-mono block uppercase">RECORD NEW PAYMENT RECEIPT</span>

        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">DATE RECEIVED</label>
            <input
              type="date"
              value={paymentDate}
              onChange={(e) => setPaymentDate(e.target.value)}
              className="w-full text-xs rounded-xl bg-white/50 border border-gray-200/50 p-2.5 outline-none font-bold text-gray-800"
              required
            />
          </div>
          
          <div>
            <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">AMOUNT RECEIVED ({currency})</label>
            <input
              type="number"
              step="0.01"
              value={amountStr}
              onChange={(e) => setAmountStr(e.target.value)}
              placeholder="0.00"
              className="w-full text-xs rounded-xl bg-white/50 border border-gray-200/50 p-2.5 outline-none font-bold text-gray-800 text-right"
              required
            />
          </div>
        </div>

        {/* Pay period ranges inside payment */}
        <div className="bg-white/30 border border-gray-100 rounded-2xl p-3.5 space-y-3">
          <span className="block text-[10px] text-gray-400 font-mono uppercase tracking-widest">FOR EARNING PAY PERIOD</span>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-[9px] text-gray-400 font-mono mb-1 uppercase">START RANGE</label>
              <input
                type="date"
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
                className="w-full text-xs rounded-xl bg-white/50 border border-gray-200/50 p-2 outline-none text-gray-700"
              />
            </div>
            <div>
              <label className="block text-[9px] text-gray-400 font-mono mb-1 uppercase">END RANGE</label>
              <input
                type="date"
                value={endDate}
                onChange={(e) => setEndDate(e.target.value)}
                className="w-full text-xs rounded-xl bg-white/50 border border-gray-200/50 p-2 outline-none text-gray-700"
              />
            </div>
          </div>
          <div className="text-[10px] text-gray-400 font-mono text-center">
            Link received amount values to appropriate days logged above.
          </div>
        </div>

        <div>
          <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">NOTES / MEMO</label>
          <input
            type="text"
            placeholder="E.g., Bank Transfer, cash deposit, first week of June bonus..."
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            className="w-full text-xs rounded-xl bg-white/50 border border-gray-200/50 p-2.5 outline-none text-gray-800"
          />
        </div>

        <button
          type="submit"
          className="w-full rounded-2xl bg-blue-600 hover:bg-blue-700 text-white font-extrabold py-3 text-center transition tracking-wide text-xs font-mono uppercase shadow-sm"
        >
          📂 Record Ledger Receipt
        </button>
      </form>

      {/* Historical Ledger Receipts */}
      <div className="space-y-4">
        <span className="text-xs font-black tracking-wider text-gray-400 font-mono block uppercase">LEDGER HISTORICAL RECEIPTS ({payments.length})</span>
        
        {payments.length === 0 ? (
          <div className="rounded-3xl bg-white/30 border border-white/10 p-8 text-center text-sm text-gray-400 font-mono">
            📒 Ledger is currently empty.
          </div>
        ) : (
          [...payments].sort((a,b) => b.paymentDate.localeCompare(a.paymentDate)).map(p => (
            <div key={p.id} className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/55 p-4 shadow-sm flex items-center justify-between">
              <div className="space-y-1">
                <span className="text-sm font-black text-gray-800 block">
                  {DateTimeUtils.formatDisplayDate(p.paymentDate)}
                </span>
                <span className="text-[10px] text-gray-400 font-mono block uppercase">
                  Period: {DateTimeUtils.formatDisplayDate(p.payPeriodStartDate)} to {DateTimeUtils.formatDisplayDate(p.payPeriodEndDate)}
                </span>
                {p.notes && (
                  <p className="text-xs text-gray-500 font-mono mt-1 border-l border-gray-200 pl-2 leading-relaxed">
                    {p.notes}
                  </p>
                )}
              </div>

              <div className="text-right space-y-2 pl-2">
                <span className="text-lg font-black text-purple-700 block">
                  {DateTimeUtils.formatMoney(p.amountPaid, currency)}
                </span>
                <button
                  onClick={() => onDeletePayment(p.id)}
                  className="text-[10px] text-red-500 hover:text-red-700 transition font-mono font-black border-none"
                >
                  DELETE RECEIPT
                </button>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
};
