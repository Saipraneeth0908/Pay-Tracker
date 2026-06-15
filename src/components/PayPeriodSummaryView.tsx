import React, { useState } from 'react';
import { WorkEntryWithDetails, Settings } from '../types';
import { DateTimeUtils } from '../utils/dateTime';
import { Exporter } from '../utils/exporter';

interface PayPeriodSummaryViewProps {
  workEntries: WorkEntryWithDetails[];
  settings: Settings;
}

export const PayPeriodSummaryView: React.FC<PayPeriodSummaryViewProps> = ({
  workEntries,
  settings,
}) => {
  const currency = settings.defaultCurrencySymbol;

  // Initial custom range is first of current month vs today
  const initStart = () => {
    const d = new Date();
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    return `${year}-${month}-01`;
  };

  const [startDate, setStartDate] = useState(initStart());
  const [endDate, setEndDate] = useState(DateTimeUtils.getCurrentDateStr());

  // Filter entries in selected range
  const periodEntries = workEntries.filter(item => {
    return item.entry.date >= startDate && item.entry.date <= endDate;
  }).sort((a,b) => b.entry.date.localeCompare(a.entry.date));

  // Compute calculated metrics for custom range
  let totalMinutes = 0;
  let grossRangePay = 0;
  let miscRangeAmount = 0;

  periodEntries.forEach(item => {
    let dayMins = 0;
    item.shifts.forEach(s => {
      const sm = DateTimeUtils.parseTimeToMinutes(s.startTime);
      const em = DateTimeUtils.parseTimeToMinutes(s.endTime);
      dayMins += DateTimeUtils.calculateDurationMinutes(sm, em);
    });

    totalMinutes += dayMins;
    const decHours = DateTimeUtils.calculateDecimalHours(dayMins, settings.roundingMethod);
    grossRangePay += decHours * item.entry.hourlyRate;
    miscRangeAmount += item.miscellaneous.reduce((acc, curr) => acc + curr.amount, 0);
  });

  const rangeGrandTotal = grossRangePay + miscRangeAmount;
  const rangeDecimalHours = DateTimeUtils.calculateDecimalHours(totalMinutes, settings.roundingMethod);

  const handleExportRange = () => {
    if (periodEntries.length === 0) {
      alert('No entries found within specified date range!');
      return;
    }
    Exporter.downloadExcelCsv(periodEntries, currency, `Wages_CustomPeriod_${startDate}_to_${endDate}.csv`);
  };

  return (
    <div className="space-y-6 pb-20">
      <div>
        <h1 className="text-2xl font-black tracking-tight text-gray-900 font-sans">Period Calculator</h1>
        <p className="text-xs text-gray-500 font-mono">Custom range statistics & payouts</p>
      </div>

      {/* Date Range Selection Board */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-3">
        <span className="text-[10px] font-black tracking-wider text-gray-400 font-mono uppercase block">DEFINE DATE BOUNDARIES</span>
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="block text-[9px] text-gray-400 font-mono mb-1 uppercase">START DATE</label>
            <input
              type="date"
              value={startDate}
              onChange={(e) => setStartDate(e.target.value)}
              className="w-full text-xs rounded-xl bg-white/50 border border-gray-200/50 p-2.5 outline-none font-bold text-gray-800"
            />
          </div>
          <div>
            <label className="block text-[9px] text-gray-400 font-mono mb-1 uppercase">END DATE</label>
            <input
              type="date"
              value={endDate}
              onChange={(e) => setEndDate(e.target.value)}
              className="w-full text-xs rounded-xl bg-white/50 border border-gray-200/50 p-2.5 outline-none font-bold text-gray-800"
            />
          </div>
        </div>
        <div className="text-[10px] text-gray-400 font-mono text-center pt-1 flex justify-between items-center px-1">
          <span>Calculating for: {periodEntries.length} logged workdays</span>
          <button
            onClick={handleExportRange}
            className="text-xs text-blue-600 hover:text-blue-800 font-bold transition font-sans"
          >
            📥 Export Custom Range CSV
          </button>
        </div>
      </div>

      {/* Calculations summary panel Board */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-4">
        <span className="text-[10px] font-black tracking-wider text-gray-400 font-mono uppercase block">RANGE CALCULATION SUMMARY</span>

        <div className="space-y-2 text-xs font-mono text-gray-600 pl-1">
          <div className="flex justify-between">
            <span>Range Start Limit:</span>
            <span className="font-bold text-gray-800">{DateTimeUtils.formatDisplayDate(startDate)}</span>
          </div>
          <div className="flex justify-between">
            <span>Range End Limit:</span>
            <span className="font-bold text-gray-800">{DateTimeUtils.formatDisplayDate(endDate)}</span>
          </div>
          
          <hr className="border-gray-200/30 my-2" />

          <div className="flex justify-between">
            <span>Total Hours Compiled:</span>
            <span className="font-bold text-gray-950">{rangeDecimalHours.toFixed(2)} decimal hrs</span>
          </div>
          <div className="flex justify-between">
            <span>Base wages earnings:</span>
            <span className="font-bold text-gray-950">{DateTimeUtils.formatMoney(grossRangePay, currency)}</span>
          </div>
          <div className="flex justify-between">
            <span>Additional misc amounts:</span>
            <span className="font-bold text-blue-600">+{DateTimeUtils.formatMoney(miscRangeAmount, currency)}</span>
          </div>

          <hr className="border-gray-200/40 my-1" />

          <div className="flex justify-between text-sm font-black text-gray-900 pt-1.5">
            <span>PERIOD NET GRAND TOTAL:</span>
            <span className="text-emerald-700 text-lg font-extrabold">{DateTimeUtils.formatMoney(rangeGrandTotal, currency)}</span>
          </div>
        </div>
      </div>

      {/* Matching Days Worksheets */}
      <div className="space-y-4">
        <span className="text-xs font-black tracking-wider text-gray-400 font-mono block uppercase">ENTRIES LIST IN SELECTION RANGE ({periodEntries.length})</span>
        
        {periodEntries.length === 0 ? (
          <div className="rounded-3xl bg-white/30 border border-white/10 p-8 text-center text-sm text-gray-400 font-mono">
            📯 No entries registered in this range coordinate.
          </div>
        ) : (
          <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/55 p-3.5 space-y-2">
            {periodEntries.map(item => {
              let itemMins = 0;
              item.shifts.forEach(s => {
                const sm = DateTimeUtils.parseTimeToMinutes(s.startTime);
                const em = DateTimeUtils.parseTimeToMinutes(s.endTime);
                itemMins += DateTimeUtils.calculateDurationMinutes(sm, em);
              });

              const itemDec = DateTimeUtils.calculateDecimalHours(itemMins, settings.roundingMethod);
              const itemBase = itemDec * item.entry.hourlyRate;
              const itemMisc = item.miscellaneous.reduce((acc, curr) => acc + curr.amount, 0);
              const itemTotal = itemBase + itemMisc;

              return (
                <div key={item.entry.id} className="flex justify-between items-center text-xs border-b border-gray-100 last:border-none pb-2 pt-1">
                  <div className="space-y-0.5">
                    <span className="font-black text-gray-800 font-sans block">
                      {DateTimeUtils.formatDisplayDate(item.entry.date)}
                    </span>
                    <span className="text-[10px] text-gray-400 font-mono block">
                      {DateTimeUtils.formatMinutesToHrsMins(itemMins)} ({itemDec.toFixed(2)} decimal hrs)
                    </span>
                  </div>
                  <span className="font-bold text-gray-900 text-right">
                    {DateTimeUtils.formatMoney(itemTotal, currency)}
                  </span>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
