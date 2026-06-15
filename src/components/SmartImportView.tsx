import React, { useState } from 'react';
import { Settings, ParsedWorkDay } from '../types';
import { SmartParser } from '../utils/parser';
import { DateTimeUtils } from '../utils/dateTime';

interface SmartImportViewProps {
  settings: Settings;
  onImportBulk: (validParsedDays: ParsedWorkDay[]) => void;
  onDone: () => void;
}

export const SmartImportView: React.FC<SmartImportViewProps> = ({
  settings,
  onImportBulk,
  onDone,
}) => {
  const currency = settings.defaultCurrencySymbol;

  const [rawText, setRawText] = useState('');
  const [parsedItems, setParsedItems] = useState<ParsedWorkDay[]>([]);
  const [isParsed, setIsParsed] = useState(false);

  // Suggested Sample notes pre-fill
  const sampleNote = `Thursday, 14th : 6:30 pm - 9:50 pm\nFriday, 15th : 9:00 am - 7:15 pm alone\nSaturday, 16th : 6 pm - 9pm\n8am - 6:30 pm + 8pm - 8:45 pm`;

  const handleParse = () => {
    if (!rawText.trim()) {
      alert('Please fill or paste notes first!');
      return;
    }
    const results = SmartParser.parseRawText(rawText);
    setParsedItems(results);
    setIsParsed(true);
  };

  const handleUpdateItem = (index: number, key: keyof ParsedWorkDay, value: any) => {
    const updated = [...parsedItems];
    updated[index] = { ...updated[index], [key]: value };
    // Check if we manually corrected it and it's no longer uncertain
    if (key === 'date' || key === 'shifts') {
      const item = updated[index];
      const hasShifts = item.shifts.length > 0;
      const isOk = item.date && hasShifts;
      updated[index].isUncertain = !isOk;
      if (isOk) {
        updated[index].errorMessage = '';
      }
    }
    setParsedItems(updated);
  };

  const alertCount = parsedItems.filter(p => p.isUncertain).length;
  const validItems = parsedItems.filter(p => !p.isUncertain);

  const handleSaveBulk = () => {
    if (validItems.length === 0) {
      alert('No valid parsed days to import! Correct red rows first or adjust text.');
      return;
    }
    onImportBulk(validItems);
    alert(`Successfully imported ${validItems.length} daily logs!`);
    setIsParsed(false);
    setRawText('');
    setParsedItems([]);
    onDone();
  };

  return (
    <div className="space-y-6 pb-20">
      <div>
        <h1 className="text-2xl font-black tracking-tight text-gray-900 font-sans">Smart Note Parser</h1>
        <p className="text-xs text-gray-500 font-mono">Convert rough copy-paste notes to shifts</p>
      </div>

      {/* Input Box Card */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-4">
        <div className="flex justify-between items-center text-xs font-mono uppercase tracking-widest text-gray-400">
          <span>PASTE RAW DAILY NOTES</span>
          <button
            type="button"
            onClick={() => setRawText(sampleNote)}
            className="text-blue-600 font-black border-none cursor-pointer"
          >
            📋 Use Sample Text
          </button>
        </div>

        <textarea
          rows={5}
          value={rawText}
          onChange={(e) => setRawText(e.target.value)}
          placeholder={`E.g.\nThursday, 14th : 6:30 pm - 9:50 pm\nFriday, 15th : 9:00 am - 7:15 pm alone`}
          className="w-full text-xs rounded-2xl bg-white/60 border border-gray-200/50 p-3 outline-none font-mono text-gray-800 leading-relaxed"
        />

        <button
          onClick={handleParse}
          className="w-full rounded-2xl bg-blue-600 hover:bg-blue-700 text-white font-extrabold py-3 text-center text-xs font-mono tracking-wide uppercase transition shadow-sm"
        >
          ⚡ Analyze text and parse log
        </button>
      </div>

      {/* Parser Previews results list */}
      {isParsed && (
        <div className="space-y-4">
          <div className="flex justify-between items-center px-1">
            <span className="text-xs font-black tracking-wider text-gray-400 font-mono uppercase">ANALYST SHIFT INTERPRETATION</span>
            <span className="text-xs font-black font-mono px-2 py-0.5 rounded-lg bg-gray-100 text-gray-800">
              {validItems.length} / {parsedItems.length} Valid
            </span>
          </div>

          {/* Uncertainty alert */}
          {alertCount > 0 && (
            <div className="rounded-2xl border border-red-200/30 bg-red-50/75 p-4 text-xs font-mono text-red-800 space-y-1">
              <span className="font-black text-red-950 uppercase block">⚠️ ACTION REQUIRED</span>
              <p>Found {alertCount} rows with uncertain date mappings or corrupt times. Please review standard format inputs below.</p>
            </div>
          )}

          {/* Parsed list cards */}
          <div className="space-y-4">
            {parsedItems.map((item, idx) => {
              const borderClass = item.isUncertain
                ? 'border-red-400/90 bg-red-50/40'
                : 'border-white/55 bg-white/45';

              return (
                <div
                  key={idx}
                  className={`rounded-3xl border p-4 shadow-sm space-y-3 transition-colors ${borderClass}`}
                >
                  <div className="flex justify-between items-start">
                    <div className="space-y-1 flex-1">
                      {/* Interactive Date Parser Field */}
                      <div className="flex items-center gap-1.5 flex-wrap">
                        <input
                          type="date"
                          value={item.date}
                          onChange={(e) => handleUpdateItem(idx, 'date', e.target.value)}
                          className="text-xs bg-white/80 border border-gray-200 rounded-xl p-1 outline-none font-bold text-gray-800"
                        />
                        {item.isAlone && (
                          <span className="bg-purple-100 text-purple-800 text-[9px] uppercase font-mono px-1 rounded-md font-bold">
                            ALONE
                          </span>
                        )}
                      </div>
                      <span className="text-[10px] text-gray-400 font-mono block pl-1">
                        Parsed Day Name: <span className="font-bold text-gray-700">{item.dayOfWeek || 'Unknown'}</span>
                      </span>
                    </div>

                    <button
                      onClick={() => handleUpdateItem(idx, 'isAlone', !item.isAlone)}
                      className={`text-[9px] font-mono font-black border rounded-lg px-2 py-1 ${
                        item.isAlone ? 'bg-purple-100 text-purple-800 border-purple-200' : 'bg-gray-100 text-gray-600 border-gray-200'
                      }`}
                    >
                      Toggle Alone
                    </button>
                  </div>

                  {/* Parse error if uncertain */}
                  {item.isUncertain && (
                    <div className="text-[10px] font-mono italic text-red-600 bg-red-50 p-2 rounded-xl border border-red-100">
                      Error: {item.errorMessage}
                    </div>
                  )}

                  {/* Shifts logged */}
                  <div className="space-y-1 text-xs font-mono">
                    <span className="text-[9px] font-black text-gray-400 uppercase tracking-widest pl-1">INTERPRETED SHIFTS</span>
                    {item.shifts.length === 0 ? (
                      <p className="text-gray-400 italic pl-1">No shifts parsed. Modify row above manually.</p>
                    ) : (
                      item.shifts.map((sh, sidx) => (
                        <div key={sidx} className="flex justify-between pl-1 bg-white/20 p-1 rounded-lg">
                          <span>⏱️ {sh.displayStartTime} to {sh.displayEndTime}</span>
                          <span className="text-[10px] text-gray-400">({sh.startTime} - {sh.endTime})</span>
                        </div>
                      ))
                    )}
                  </div>

                  {/* Notes input */}
                  <div>
                    <label className="text-[9px] text-gray-400 font-mono block pl-1 mb-0.5">LINE NOTES</label>
                    <input
                      type="text"
                      value={item.notes}
                      onChange={(e) => handleUpdateItem(idx, 'notes', e.target.value)}
                      placeholder="Add shift details..."
                      className="text-xs w-full bg-white/80 border border-gray-200 rounded-xl p-1.5 outline-none font-mono text-gray-700"
                    />
                  </div>

                  {/* Original raw representation */}
                  <div className="text-[10px] text-gray-400 font-mono italic pl-1 pt-1 border-t border-gray-200/20">
                    Original note line: "{item.originalLine}"
                  </div>
                </div>
              );
            })}
          </div>

          {/* Bulk Import trigger panel */}
          <div className="rounded-3xl bg-white/65 backdrop-blur-md border border-white/75 p-5 shadow-sm space-y-4">
            <div className="flex justify-between items-center text-xs font-mono">
              <span>Ready for insertion database:</span>
              <span className="text-sm font-black text-emerald-600">{validItems.length} Valid log entries</span>
            </div>
            
            <div className="flex gap-3">
              <button
                onClick={() => {
                  setParsedItems([]);
                  setIsParsed(false);
                }}
                className="flex-1 rounded-2xl bg-gray-200 hover:bg-gray-300 text-gray-700 font-bold py-3 text-center text-xs uppercase cursor-pointer transition"
              >
                Clear/Reset
              </button>
              <button
                onClick={handleSaveBulk}
                className="flex-1 rounded-2xl bg-blue-600 hover:bg-blue-700 text-white font-extrabold py-3 text-center text-xs uppercase cursor-pointer transition shadow-sm"
              >
                💾 Save {validItems.length} Valid Logs
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
