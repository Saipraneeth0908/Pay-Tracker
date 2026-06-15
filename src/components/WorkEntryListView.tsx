import React, { useState } from 'react';
import { WorkEntryWithDetails, Settings } from '../types';
import { DateTimeUtils } from '../utils/dateTime';
import { Exporter } from '../utils/exporter';

interface WorkEntryListViewProps {
  entries: WorkEntryWithDetails[];
  settings: Settings;
  onEdit: (entry: WorkEntryWithDetails) => void;
  onDelete: (id: string) => void;
}

export const WorkEntryListView: React.FC<WorkEntryListViewProps> = ({
  entries,
  settings,
  onEdit,
  onDelete
}) => {
  const currency = settings.defaultCurrencySymbol;

  // Search & Filter state
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedMonth, setSelectedMonth] = useState<string>(''); // YYYY-MM format

  // Expandable collapse ids
  const [expandedIds, setExpandedIds] = useState<Record<string, boolean>>({});

  const toggleExpand = (id: string) => {
    setExpandedIds(prev => ({ ...prev, [id]: !prev[id] }));
  };

  // Extract unique months from all entries for filter select option
  const monthsSet = new Set<string>();
  entries.forEach(e => {
    const parts = e.entry.date.split('-');
    if (parts.length >= 2) {
      monthsSet.add(`${parts[0]}-${parts[1]}`);
    }
  });
  const monthOptions = Array.from(monthsSet).sort((a, b) => b.localeCompare(a));

  // Perform search and filtering
  const filtered = entries.filter(item => {
    // 1. Month filter
    if (selectedMonth) {
      if (!item.entry.date.startsWith(selectedMonth)) {
        return false;
      }
    }

    // 2. Search queries
    if (searchQuery) {
      const q = searchQuery.toLowerCase();
      const matchDate = item.entry.date.includes(q);
      const matchDay = item.entry.dayOfWeek.toLowerCase().includes(q);
      const matchNotes = item.entry.notes.toLowerCase().includes(q);
      const matchMisc = item.miscellaneous.some(m => m.description.toLowerCase().includes(q));
      return matchDate || matchDay || matchNotes || matchMisc;
    }

    return true;
  }).sort((a, b) => b.entry.date.localeCompare(a.entry.date)); // descending dates

  const handleExportAll = () => {
    if (filtered.length === 0) {
      alert('No entries to export!');
      return;
    }
    Exporter.downloadExcelCsv(filtered, currency, `Wages_Export_${selectedMonth || 'all'}.csv`);
  };

  return (
    <div className="space-y-6 pb-20">
      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-2xl font-black tracking-tight text-gray-900">Work Entries</h1>
          <p className="text-xs text-gray-500 font-mono">Manage logged sheets history</p>
        </div>
        <button
          onClick={handleExportAll}
          className="bg-emerald-600 hover:bg-emerald-700 text-white rounded-2xl px-4 py-2 text-xs font-bold font-mono shadow transition"
        >
          📥 Export Excel
        </button>
      </div>

      {/* Filter and Search Layout Card */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-4 shadow-sm space-y-3">
        <div className="grid grid-cols-5 gap-2">
          {/* Search Field */}
          <input
            type="text"
            placeholder="Search notes, days, descriptors..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="col-span-3 text-xs w-full rounded-2xl bg-white/60 border border-gray-200/50 p-3 outline-none text-gray-800"
          />

          {/* Month selector */}
          <select
            value={selectedMonth}
            onChange={(e) => setSelectedMonth(e.target.value)}
            className="col-span-2 text-xs rounded-2xl bg-white/60 border border-gray-200/50 p-2 outline-none font-bold text-gray-700"
          >
            <option value="">Month: All</option>
            {monthOptions.map(m => {
              const [year, month] = m.split('-');
              const dateObj = new Date(parseInt(year, 10), parseInt(month, 10) - 1, 1);
              const label = dateObj.toLocaleDateString('en-US', { month: 'short', year: 'numeric' });
              return (
                <option key={m} value={m}>
                  {label}
                </option>
              );
            })}
          </select>
        </div>

        <div className="flex justify-between text-[11px] font-mono text-gray-500 px-1">
          <span>Results count: {filtered.length} entries</span>
          {selectedMonth && (
            <button
              onClick={() => setSelectedMonth('')}
              className="text-red-500 font-bold"
            >
              Clear Month Filter
            </button>
          )}
        </div>
      </div>

      {/* Entries List */}
      <div className="space-y-4">
        {filtered.length === 0 ? (
          <div className="rounded-3xl bg-white/30 border border-white/10 p-8 text-center text-sm text-gray-400 font-mono">
            📭 No matching entries logged yet.
          </div>
        ) : (
          filtered.map(item => {
            const id = item.entry.id;
            const isExpanded = !!expandedIds[id];

            // Compute total minutes for specific row
            let totalMins = 0;
            item.shifts.forEach(s => {
              const sm = DateTimeUtils.parseTimeToMinutes(s.startTime);
              const em = DateTimeUtils.parseTimeToMinutes(s.endTime);
              totalMins += DateTimeUtils.calculateDurationMinutes(sm, em);
            });

            const decHours = DateTimeUtils.calculateDecimalHours(totalMins, settings.roundingMethod);
            const baseWages = decHours * item.entry.hourlyRate;
            const miscSum = item.miscellaneous.reduce((acc, curr) => acc + curr.amount, 0);
            const grandTotal = baseWages + miscSum;

            return (
              <div
                key={id}
                className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/55 shadow-sm overflow-hidden transition-all duration-300"
              >
                {/* Header Row Clickable for Expansion */}
                <div
                  onClick={() => toggleExpand(id)}
                  className="p-4 cursor-pointer hover:bg-white/10 flex items-center justify-between"
                >
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <span className="text-sm font-black text-gray-800">
                        {DateTimeUtils.formatDisplayDate(item.entry.date)}
                      </span>
                      {item.entry.isAlone && (
                        <span className="bg-purple-100 text-purple-800 text-[10px] uppercase font-mono font-black tracking-wider px-1.5 py-0.5 rounded-md">
                          Alone
                        </span>
                      )}
                    </div>
                    <span className="text-xs text-gray-500 font-mono block">
                      🕒 {DateTimeUtils.formatMinutesToHrsMins(totalMins)} total ({decHours.toFixed(2)} decimal)
                    </span>
                  </div>

                  <div className="text-right space-y-1">
                    <span className="text-base font-black text-emerald-600 block">
                      {DateTimeUtils.formatMoney(grandTotal, currency)}
                    </span>
                    <span className="text-[10px] text-gray-400 font-mono uppercase block">
                      {isExpanded ? '▲ LESS INFO' : '▼ MORE INFO'}
                    </span>
                  </div>
                </div>

                {/* Collapsible Details Panel */}
                {isExpanded && (
                  <div className="bg-white/30 border-t border-white/45 p-4 space-y-4 text-xs font-mono text-gray-600">
                    {/* Shift blocks mapping */}
                    <div className="space-y-1">
                      <span className="text-[10px] font-black text-gray-400 uppercase tracking-widest block mb-1">
                        SHIFT BLOCKS
                      </span>
                      {item.shifts.map((sh, sidx) => {
                        const sm = DateTimeUtils.parseTimeToMinutes(sh.startTime);
                        const em = DateTimeUtils.parseTimeToMinutes(sh.endTime);
                        const dur = DateTimeUtils.calculateDurationMinutes(sm, em);
                        return (
                          <div key={sidx} className="flex justify-between pl-1">
                            <span>• Block {sidx + 1}: {sh.startTime} - {sh.endTime}</span>
                            <span className="font-bold text-gray-700">({DateTimeUtils.formatDecimalHoursDisplay(dur / 60)} hrs)</span>
                          </div>
                        );
                      })}
                    </div>

                    {/* Breakdown details */}
                    <div className="space-y-1 border-t border-gray-200/40 pt-2 text-[11px]">
                      <div className="flex justify-between">
                        <span>Hourly calculation rate:</span>
                        <span className="font-bold text-gray-800">{DateTimeUtils.formatMoney(item.entry.hourlyRate, currency)}/hr</span>
                      </div>
                      <div className="flex justify-between">
                        <span>Base salary subtotal:</span>
                        <span className="font-bold text-gray-800">{DateTimeUtils.formatMoney(baseWages, currency)}</span>
                      </div>
                      
                      {item.miscellaneous.length > 0 && (
                        <div className="space-y-1 border-t border-gray-100 my-1 pt-1.5">
                          <span className="text-[9px] font-black text-blue-400 uppercase">EXTRA EXPENSES</span>
                          {item.miscellaneous.map((m, midx) => (
                            <div key={midx} className="flex justify-between text-[11px] text-blue-700 pl-1">
                              <span>• {m.description}:</span>
                              <span className="font-bold">+{DateTimeUtils.formatMoney(m.amount, currency)}</span>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>

                    {/* Notes item */}
                    {item.entry.notes && (
                      <div className="bg-white/50 border border-gray-100/50 p-2.5 rounded-xl space-y-1">
                        <span className="text-[9px] font-black text-gray-400 uppercase">NOTES / WORK DETAILS</span>
                        <p className="text-gray-700 text-[11px] leading-relaxed whitespace-pre-wrap">{item.entry.notes}</p>
                      </div>
                    )}

                    {/* Modification trigger Buttons */}
                    <div className="pt-2 border-t border-gray-200/40 flex justify-end gap-3 font-bold font-sans">
                      <button
                        onClick={() => onDelete(item.entry.id)}
                        className="bg-red-50 hover:bg-red-100 text-red-600 rounded-xl px-4 py-2 text-xs transition"
                      >
                        Delete Log
                      </button>
                      <button
                        onClick={() => onEdit(item)}
                        className="bg-blue-600 hover:bg-blue-700 text-white rounded-xl px-4 py-2 text-xs transition shadow-sm"
                      >
                        Edit Entry
                      </button>
                    </div>
                  </div>
                )}
              </div>
            );
          })
        )}
      </div>
    </div>
  );
};
