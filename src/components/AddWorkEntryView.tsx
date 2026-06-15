import React, { useState, useEffect } from 'react';
import { Settings, WorkEntryWithDetails, Shift, MiscellaneousExpense } from '../types';
import { DateTimeUtils } from '../utils/dateTime';

interface AddWorkEntryViewProps {
  settings: Settings;
  editingEntry: WorkEntryWithDetails | null;
  onSave: (
    date: string,
    isAlone: boolean,
    hourlyRate: number,
    notes: string,
    shifts: { startTime: string; endTime: string }[],
    miscellaneous: { description: string; amount: number }[]
  ) => void;
  onCancel: () => void;
}

export const AddWorkEntryView: React.FC<AddWorkEntryViewProps> = ({
  settings,
  editingEntry,
  onSave,
  onCancel,
}) => {
  const currency = settings.defaultCurrencySymbol;

  // 1. Core Fields
  const [selectedDate, setSelectedDate] = useState(DateTimeUtils.getCurrentDateStr());
  const [isAlone, setIsAlone] = useState(false);
  const [hourlyRate, setHourlyRate] = useState(11.0);
  const [notes, setNotes] = useState('');

  // 2. Shifts
  const [shiftsList, setShiftsList] = useState<{ startTime: string; endTime: string }[]>([]);

  // 3. Miscellaneous
  const [miscDescription, setMiscDescription] = useState('');
  const [miscAmountStr, setMiscAmountStr] = useState('');

  // Pre-populate or reset
  useEffect(() => {
    if (editingEntry) {
      const { entry, shifts, miscellaneous } = editingEntry;
      setSelectedDate(entry.date);
      setIsAlone(entry.isAlone);
      setHourlyRate(entry.hourlyRate);
      setNotes(entry.notes);

      setShiftsList(shifts.map(s => ({ startTime: s.startTime, endTime: s.endTime })));

      const firstMisc = miscellaneous[0];
      if (firstMisc) {
        setMiscDescription(firstMisc.description);
        setMiscAmountStr(firstMisc.amount > 0 ? firstMisc.amount.toString() : '');
      } else {
        setMiscDescription('');
        setMiscAmountStr('');
      }
    } else {
      setSelectedDate(DateTimeUtils.getCurrentDateStr());
      setIsAlone(false);
      setHourlyRate(settings.normalHourlyRate);
      setNotes('');
      setShiftsList([{ startTime: '09:00', endTime: '17:00' }]);
      setMiscDescription('');
      setMiscAmountStr('');
    }
  }, [editingEntry, settings]);

  // Sync hourly rate based on isAlone when NOT editing (or when creating new)
  useEffect(() => {
    if (!editingEntry) {
      setHourlyRate(isAlone ? settings.aloneHourlyRate : settings.normalHourlyRate);
    }
  }, [isAlone, settings, editingEntry]);

  const addShiftRow = () => {
    setShiftsList([...shiftsList, { startTime: '09:00', endTime: '17:00' }]);
  };

  const removeShiftRow = (index: number) => {
    if (shiftsList.length > 1) {
      setShiftsList(shiftsList.filter((_, idx) => idx !== index));
    }
  };

  const updateShift = (index: number, key: 'startTime' | 'endTime', value: string) => {
    const updated = [...shiftsList];
    updated[index] = { ...updated[index], [key]: value };
    setShiftsList(updated);
  };

  // Perform real-time totals calculations
  let totalMinutes = 0;
  shiftsList.forEach(s => {
    const startMin = DateTimeUtils.parseTimeToMinutes(s.startTime);
    const endMin = DateTimeUtils.parseTimeToMinutes(s.endTime);
    const duration = DateTimeUtils.calculateDurationMinutes(startMin, endMin);
    totalMinutes += duration;
  });

  const decimalHours = DateTimeUtils.calculateDecimalHours(totalMinutes, settings.roundingMethod);
  const basePay = decimalHours * hourlyRate;
  const parsedMiscAmount = parseFloat(miscAmountStr) || 0;
  const dailyGrandTotal = basePay + parsedMiscAmount;

  const dayOfWeekName = DateTimeUtils.getDayOfWeek(selectedDate);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const miscs = miscDescription.trim() || parsedMiscAmount > 0 
      ? [{ description: miscDescription.trim() || 'Extra Item', amount: parsedMiscAmount }]
      : [];
    
    onSave(
      selectedDate,
      isAlone,
      hourlyRate,
      notes.trim(),
      shiftsList,
      miscs
    );
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-6 pb-20">
      <div>
        <h1 className="text-2xl font-black tracking-tight text-gray-900">
          {editingEntry ? 'Edit Work Entry' : 'Add Work Entry'}
        </h1>
        <p className="text-xs text-gray-500 font-mono">Fill out daily shift logs</p>
      </div>

      {/* Date Selection Card */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-4">
        <label className="block text-xs font-black tracking-wider text-gray-400 font-mono uppercase">DATE SELECTOR</label>
        <div className="space-y-2">
          <input
            type="date"
            value={selectedDate}
            onChange={(e) => setSelectedDate(e.target.value)}
            className="w-full rounded-2xl bg-white/60 border border-gray-200/60 p-3 outline-none font-bold text-gray-800"
            required
          />
          <div className="text-xs font-bold text-blue-700 font-mono pl-1">
            🗓️ Day of Week: {dayOfWeekName || 'Unknown'}
          </div>
        </div>
      </div>

      {/* Shift Times Management Card */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-4">
        <div className="flex justify-between items-center">
          <label className="block text-xs font-black tracking-wider text-gray-400 font-mono uppercase">SHIFT TIMES (SPLITS SUPPORTED)</label>
          <button
            type="button"
            onClick={addShiftRow}
            className="bg-blue-600 hover:bg-blue-700 text-white rounded-xl px-3 py-1 text-xs font-bold transition flex items-center gap-1 shadow-sm"
          >
            <span>+ Add Split</span>
          </button>
        </div>

        <div className="space-y-3">
          {shiftsList.map((shift, idx) => {
            const rowStartMin = DateTimeUtils.parseTimeToMinutes(shift.startTime);
            const rowEndMin = DateTimeUtils.parseTimeToMinutes(shift.endTime);
            const durationMins = DateTimeUtils.calculateDurationMinutes(rowStartMin, rowEndMin);
            const displayHours = DateTimeUtils.formatDecimalHoursDisplay(durationMins / 60);

            return (
              <div key={idx} className="bg-white/40 border border-gray-100 rounded-2xl p-3 space-y-3">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-black text-gray-500 font-mono">SHIFT BLOCK #{idx + 1}</span>
                  {shiftsList.length > 1 && (
                    <button
                      type="button"
                      onClick={() => removeShiftRow(idx)}
                      className="text-red-500 hover:text-red-700 text-xs font-bold font-mono"
                    >
                      Remove
                    </button>
                  )}
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">START TIME</label>
                    <input
                      type="time"
                      value={shift.startTime}
                      onChange={(e) => updateShift(idx, 'startTime', e.target.value)}
                      className="w-full rounded-xl bg-white/50 border border-gray-200/50 p-2 outline-none text-sm font-bold text-gray-700"
                      required
                    />
                  </div>
                  <div>
                    <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">END TIME</label>
                    <input
                      type="time"
                      value={shift.endTime}
                      onChange={(e) => updateShift(idx, 'endTime', e.target.value)}
                      className="w-full rounded-xl bg-white/50 border border-gray-200/50 p-2 outline-none text-sm font-bold text-gray-700"
                      required
                    />
                  </div>
                </div>

                <div className="text-[11px] text-gray-500 font-mono text-right">
                  {displayHours} hrs calculated
                  {rowEndMin < rowStartMin && <span className="text-amber-600 font-bold ml-1">(Crossing Midnight)</span>}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Rate and Toggle Card */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-4">
        <label className="block text-xs font-black tracking-wider text-gray-400 font-mono uppercase">RATE & SPECIFICATION</label>
        
        <div className="flex items-center justify-between p-3 bg-white/40 rounded-2xl border border-gray-100">
          <div>
            <span className="text-sm font-bold text-gray-800 block">Alone Shift?</span>
            <span className="text-xs text-gray-400 font-mono">Earn higher premium rate</span>
          </div>
          <button
            type="button"
            onClick={() => setIsAlone(!isAlone)}
            className={`w-12 h-6 rounded-full transition-colors relative flex items-center px-1 ${
              isAlone ? 'bg-purple-600' : 'bg-gray-300'
            }`}
          >
            <div
              className={`w-4 h-4 rounded-full bg-white transition-transform ${
                isAlone ? 'translate-x-6' : 'translate-x-0'
              }`}
            />
          </button>
        </div>

        <div>
          <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">HOURLY RATE ({currency})</label>
          <input
            type="number"
            step="0.01"
            value={hourlyRate}
            onChange={(e) => setHourlyRate(parseFloat(e.target.value) || 0)}
            className="w-full rounded-2xl bg-white/60 border border-gray-200/60 p-3 outline-none font-bold text-gray-700"
            required
          />
        </div>

        <div>
          <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">NOTES / BRIEF SUMMARY</label>
          <textarea
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder="E.g., Stock replacement, bag deliveries..."
            className="w-full rounded-2xl bg-white/60 border border-gray-200/60 p-3 outline-none text-sm text-gray-700 min-h-[60px]"
          />
        </div>
      </div>

      {/* Miscellaneous Card */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-3">
        <label className="block text-xs font-black tracking-wider text-gray-400 font-mono uppercase">MISCELLANEOUS / EXTRA EXPENSES</label>
        
        <div className="grid grid-cols-3 gap-2">
          <div className="col-span-2">
            <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">DESCRIPTION</label>
            <input
              type="text"
              placeholder="Bagels, Bag charge, coffee..."
              value={miscDescription}
              onChange={(e) => setMiscDescription(e.target.value)}
              className="w-full rounded-xl bg-white/60 border border-gray-200/20 p-2 outline-none text-xs text-gray-700"
            />
          </div>
          <div>
            <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">AMOUNT ({currency})</label>
            <input
              type="number"
              step="0.01"
              value={miscAmountStr}
              onChange={(e) => setMiscAmountStr(e.target.value)}
              placeholder="0.00"
              className="w-full rounded-xl bg-white/60 border border-gray-200/20 p-2 outline-none text-xs font-bold text-gray-700"
            />
          </div>
        </div>
      </div>

      {/* Real-Time Preview calculations Block */}
      <div className="rounded-3xl bg-white/65 backdrop-blur-md border border-white/75 p-5 shadow-md space-y-3">
        <h3 className="text-xs font-black tracking-wider text-gray-800 font-mono">DAILY CALCULATIONS REAL-TIME PREVIEW</h3>
        
        <div className="space-y-1.5 text-xs font-mono text-gray-600">
          <div className="flex justify-between">
            <span>Total Hours Worked:</span>
            <span className="font-bold text-gray-950">{DateTimeUtils.formatDecimalHoursDisplay(decimalHours)} hrs</span>
          </div>
          <div className="flex justify-between">
            <span>Hourly rate applied:</span>
            <span className="font-bold text-gray-950">{DateTimeUtils.formatMoney(hourlyRate, currency)} / hr</span>
          </div>
          <div className="flex justify-between">
            <span>Base salary earnings:</span>
            <span className="font-bold text-gray-950">{DateTimeUtils.formatMoney(basePay, currency)}</span>
          </div>
          <div className="flex justify-between">
            <span>Extra items (Misc):</span>
            <span className="font-bold text-blue-600">+{DateTimeUtils.formatMoney(parsedMiscAmount, currency)}</span>
          </div>
          
          <hr className="border-gray-200 my-2" />
          
          <div className="flex justify-between text-sm font-bold text-gray-900 pt-1">
            <span>DAILY NET TOTAL DUE:</span>
            <span className="text-emerald-600 text-base font-extrabold">{DateTimeUtils.formatMoney(dailyGrandTotal, currency)}</span>
          </div>
        </div>
      </div>

      {/* Submission range buttons */}
      <div className="flex gap-3">
        <button
          type="button"
          onClick={onCancel}
          className="flex-1 rounded-2xl bg-gray-200 hover:bg-gray-300 text-gray-700 font-bold py-3 text-center transition"
        >
          Cancel
        </button>
        <button
          type="submit"
          className="flex-1 rounded-2xl bg-blue-600 hover:bg-blue-700 text-white font-bold py-3 text-center transition shadow-md"
        >
          Save Log
        </button>
      </div>
    </form>
  );
};
