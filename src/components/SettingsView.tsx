import React, { useState } from 'react';
import { Settings } from '../types';

interface SettingsViewProps {
  settings: Settings;
  onSaveSettings: (settings: Settings) => void;
}

export const SettingsView: React.FC<SettingsViewProps> = ({ settings, onSaveSettings }) => {
  const [normalRate, setNormalRate] = useState(settings.normalHourlyRate);
  const [aloneRate, setAloneRate] = useState(settings.aloneHourlyRate);
  const [symbol, setSymbol] = useState(settings.defaultCurrencySymbol);
  const [rounding, setRounding] = useState<'exact' | '2_decimals' | '15_minutes'>(settings.roundingMethod);
  const [payPeriod, setPayPeriod] = useState<'weekly' | 'biweekly' | 'custom'>(settings.defaultPayPeriodType);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    onSaveSettings({
      id: settings.id,
      normalHourlyRate: normalRate,
      aloneHourlyRate: aloneRate,
      defaultCurrencySymbol: symbol,
      roundingMethod: rounding,
      defaultPayPeriodType: payPeriod,
    });
    alert('Settings synced successfully!');
  };

  return (
    <form onSubmit={handleSave} className="space-y-6 pb-20">
      <div>
        <h1 className="text-2xl font-black tracking-tight text-gray-900 font-sans">Settings</h1>
        <p className="text-xs text-gray-500 font-mono">Customize global calculation values</p>
      </div>

      {/* General Hourly Rates Card */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-4">
        <span className="text-xs font-black tracking-wider text-gray-400 font-mono uppercase block">GENERAL WAGE HOURLY RATES</span>

        <div className="space-y-4">
          <div>
            <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">STANDARD HOURLY RATE ({symbol})</label>
            <input
              type="number"
              step="0.01"
              value={normalRate}
              onChange={(e) => setNormalRate(parseFloat(e.target.value) || 0)}
              className="w-full text-xs rounded-xl bg-white/60 border border-gray-200/60 p-2.5 outline-none font-bold text-gray-800"
              required
            />
          </div>

          <div>
            <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">ALONE SHIFT HOURLY RATE ({symbol})</label>
            <input
              type="number"
              step="0.01"
              value={aloneRate}
              onChange={(e) => setAloneRate(parseFloat(e.target.value) || 0)}
              className="w-full text-xs rounded-xl bg-white/60 border border-gray-200/60 p-2.5 outline-none font-bold text-gray-800"
              required
            />
          </div>

          <div>
            <label className="block text-[10px] text-gray-400 font-mono mb-1 uppercase">DEFAULT CURRENCY SYMBOL</label>
            <input
              type="text"
              maxLength={3}
              value={symbol}
              onChange={(e) => setSymbol(e.target.value || '$')}
              className="w-full text-xs rounded-xl bg-white/60 border border-gray-200/60 p-2.5 outline-none font-bold text-gray-800"
              required
            />
          </div>
        </div>
      </div>

      {/* Rounding & Fractional Card */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-4">
        <span className="text-xs font-black tracking-wider text-gray-400 font-mono uppercase block">DECIMAL ROUNDING SYSTEM</span>

        <div className="space-y-2">
          {/* Exact */}
          <label className="flex items-center gap-3 p-2.5 rounded-xl bg-white/30 border border-gray-100 hover:bg-white/50 cursor-pointer">
            <input
              type="radio"
              name="rounding"
              checked={rounding === 'exact'}
              onChange={() => setRounding('exact')}
              className="text-blue-600 focus:ring-blue-500"
            />
            <div className="text-xs space-y-0.5">
              <span className="font-bold text-gray-900 block">Exact (No pre-rounding)</span>
              <p className="text-[10px] text-gray-400 font-mono">Calculates double-precision minutes / 60 exactly</p>
            </div>
          </label>

          {/* Standard 2 Decimals */}
          <label className="flex items-center gap-3 p-2.5 rounded-xl bg-white/30 border border-gray-100 hover:bg-white/50 cursor-pointer">
            <input
              type="radio"
              name="rounding"
              checked={rounding === '2_decimals'}
              onChange={() => setRounding('2_decimals')}
              className="text-blue-600 focus:ring-blue-500"
            />
            <div className="text-xs space-y-0.5">
              <span className="font-bold text-gray-900 block">Standard (2 Decimals debt)</span>
              <p className="text-[10px] text-gray-400 font-mono">Decimal hour items rounded to standard 2-point decimals</p>
            </div>
          </label>

          {/* Quarter rounds */}
          <label className="flex items-center gap-3 p-2.5 rounded-xl bg-white/30 border border-gray-100 hover:bg-white/50 cursor-pointer">
            <input
              type="radio"
              name="rounding"
              checked={rounding === '15_minutes'}
              onChange={() => setRounding('15_minutes')}
              className="text-blue-600 focus:ring-blue-500"
            />
            <div className="text-xs space-y-0.5">
              <span className="font-bold text-gray-900 block">Quarter Hour (15 Mins grid)</span>
              <p className="text-[10px] text-gray-400 font-mono">Rounds decimal hours to nearest 0.25 block increments</p>
            </div>
          </label>
        </div>
      </div>

      {/* Pay Period Card */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-5 shadow-sm space-y-4">
        <span className="text-xs font-black tracking-wider text-gray-400 font-mono uppercase block">PAY PERIOD CLUSTERING TYPE</span>

        <div className="space-y-2">
          {/* Weekly */}
          <label className="flex items-center gap-3 p-2.5 rounded-xl bg-white/30 border border-gray-100 hover:bg-white/50 cursor-pointer">
            <input
              type="radio"
              name="payPeriod"
              checked={payPeriod === 'weekly'}
              onChange={() => setPayPeriod('weekly')}
              className="text-blue-600 focus:ring-blue-500"
            />
            <div className="text-xs space-y-0.5">
              <span className="font-bold text-gray-900 block">Weekly intervals</span>
              <p className="text-[10px] text-gray-400 font-mono">Clusters pay periods Monday to Sunday</p>
            </div>
          </label>

          {/* Biweekly */}
          <label className="flex items-center gap-3 p-2.5 rounded-xl bg-white/30 border border-gray-100 hover:bg-white/50 cursor-pointer">
            <input
              type="radio"
              name="payPeriod"
              checked={payPeriod === 'biweekly'}
              onChange={() => setPayPeriod('biweekly')}
              className="text-blue-600 focus:ring-blue-500"
            />
            <div className="text-xs space-y-0.5">
              <span className="font-bold text-gray-900 block">Bi-Weekly relative cycles</span>
              <p className="text-[10px] text-gray-400 font-mono">Splits cycles symmetrically: 1st-15th, and 16th-End-Of-Month</p>
            </div>
          </label>

          {/* Custom */}
          <label className="flex items-center gap-3 p-2.5 rounded-xl bg-white/30 border border-gray-100 hover:bg-white/50 cursor-pointer">
            <input
              type="radio"
              name="payPeriod"
              checked={payPeriod === 'custom'}
              onChange={() => setPayPeriod('custom')}
              className="text-blue-600 focus:ring-blue-500"
            />
            <div className="text-xs space-y-0.5">
              <span className="font-bold text-gray-900 block">Custom calendar month ranges</span>
              <p className="text-[10px] text-gray-400 font-mono">Organizes periods standardly via 1st-MonthEnd increments</p>
            </div>
          </label>
        </div>
      </div>

      {/* Sync Save Button */}
      <button
        type="submit"
        className="w-full rounded-2xl bg-blue-600 hover:bg-blue-700 text-white font-extrabold py-3 text-center transition tracking-wide text-xs font-mono uppercase shadow-sm"
      >
        💾 Save Settings configuration
      </button>
    </form>
  );
};
