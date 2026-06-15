import React from 'react';
import { DashboardMetrics, Settings } from '../types';
import { DateTimeUtils } from '../utils/dateTime';

interface DashboardViewProps {
  metrics: DashboardMetrics;
  settings: Settings;
  onNavigate: (route: any) => void;
}

export const DashboardView: React.FC<DashboardViewProps> = ({ metrics, settings, onNavigate }) => {
  const currency = settings.defaultCurrencySymbol;

  return (
    <div className="space-y-6">
      {/* Welcome Header */}
      <div>
        <h1 className="text-2xl font-black tracking-tight text-gray-900">Welcome back!</h1>
        <p className="text-sm text-gray-500 font-mono">PayTrack Simple Daily Workspace</p>
      </div>

      {/* Brand Outstanding Due Card */}
      <div className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-[#ff5f6d] to-[#ffc371] p-6 shadow-md text-white">
        <div className="space-y-4">
          <span className="text-xs font-black tracking-wider opacity-90 font-mono">REMAINING BALANCE DUE</span>
          <div className="flex items-center justify-between">
            <div>
              <div id="remaining-due-value" className="text-4xl font-extrabold tracking-tight">
                {DateTimeUtils.formatMoney(metrics.remainingDue, currency)}
              </div>
              <div className="text-xs opacity-90 mt-1 font-mono">
                from {DateTimeUtils.formatMoney(metrics.grossPay + metrics.miscellaneousAmount, currency)} Gross + Extras
              </div>
            </div>
            
            <div className="rounded-2xl bg-white/20 backdrop-blur-md px-4 py-2 border border-white/20">
              <span className="text-xs font-mono font-bold block opacity-95">PAID BALANCE</span>
              <span className="text-sm font-black">{DateTimeUtils.formatMoney(metrics.totalPaid, currency)}</span>
            </div>
          </div>
        </div>
      </div>

      {/* Core Counters Horizontal Row */}
      <div className="grid grid-cols-3 gap-3">
        {/* Total Hours */}
        <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-4 shadow-sm flex flex-col justify-between">
          <span className="text-[10px] font-black tracking-wider text-gray-400 font-mono uppercase">TOTAL HOURS</span>
          <div className="mt-2 text-xl font-extrabold text-gray-900 tracking-tight">
            {DateTimeUtils.formatDecimalHoursDisplay(metrics.totalHours)}
          </div>
          <span className="text-[10px] text-gray-400 mt-1">Hrs Decimal</span>
        </div>

        {/* Gross Pay */}
        <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-4 shadow-sm flex flex-col justify-between">
          <span className="text-[10px] font-black tracking-wider text-gray-400 font-mono uppercase">GROSS PAY</span>
          <div className="mt-2 text-xl font-extrabold text-blue-600 tracking-tight">
            {DateTimeUtils.formatMoney(metrics.grossPay, currency)}
          </div>
          <span className="text-[10px] text-gray-400 mt-1">Base salary</span>
        </div>

        {/* Expenses */}
        <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/50 p-4 shadow-sm flex flex-col justify-between">
          <span className="text-[10px] font-black tracking-wider text-gray-400 font-mono uppercase">EXPENSES</span>
          <div className="mt-2 text-xl font-extrabold text-emerald-600 tracking-tight">
            {DateTimeUtils.formatMoney(metrics.miscellaneousAmount, currency)}
          </div>
          <span className="text-[10px] text-gray-400 mt-1">Extra items</span>
        </div>
      </div>

      {/* Shift Breakdown Card */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/55 p-5 shadow-sm">
        <span className="text-xs font-black tracking-wider text-gray-400 font-mono block mb-3 uppercase">SHIFT TYPES BREAKDOWN</span>
        <div className="grid grid-cols-2 gap-4">
          <div className="border-r border-gray-200/50 pr-4">
            <span className="text-xs text-gray-400 block font-mono">Normal Shift Hours</span>
            <span className="text-lg font-bold text-gray-900">{DateTimeUtils.formatDecimalHoursDisplay(metrics.normalHours)} hrs</span>
          </div>
          <div className="pl-2">
            <span className="text-xs text-gray-400 block font-mono">Alone Shift Hours</span>
            <span className="text-lg font-bold text-purple-700">{DateTimeUtils.formatDecimalHoursDisplay(metrics.aloneHours)} hrs</span>
          </div>
        </div>
      </div>

      {/* Active Pay Period Summary */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/55 p-5 shadow-sm space-y-3">
        <div className="flex justify-between items-center">
          <span className="text-xs font-black tracking-wider text-gray-400 font-mono uppercase">ACTIVE PAY PERIOD</span>
          <span className="text-xs bg-blue-100 text-blue-800 font-bold font-mono px-2 py-0.5 rounded-lg">{settings.defaultPayPeriodType.toUpperCase()}</span>
        </div>
        <p className="text-xs font-bold text-gray-600 font-mono mt-1 mb-2">
          {metrics.payPeriodLabel}
        </p>
        <div className="flex items-center justify-between pt-1">
          <div>
            <span className="text-xs text-gray-400 font-mono block">Hours Worked</span>
            <span className="text-lg font-bold text-gray-900">{DateTimeUtils.formatDecimalHoursDisplay(metrics.payPeriodHours)} hrs</span>
          </div>
          <div className="text-right">
            <span className="text-xs text-gray-400 font-mono block">Estimated Income</span>
            <span className="text-xl font-extrabold text-blue-600">{DateTimeUtils.formatMoney(metrics.payPeriodTotal, currency)}</span>
          </div>
        </div>
      </div>

      {/* Calendar Week Card */}
      <div className="rounded-3xl bg-white/45 backdrop-blur-md border border-white/55 p-5 shadow-sm space-y-3">
        <span className="text-xs font-black tracking-wider text-gray-400 font-mono block uppercase">THIS CALENDAR WEEK (MON - SUN)</span>
        <div className="flex items-center justify-between pt-1">
          <div>
            <span className="text-xs text-gray-400 font-mono block">Hours Worked</span>
            <span className="text-lg font-bold text-gray-900">{DateTimeUtils.formatDecimalHoursDisplay(metrics.weekHours)} hrs</span>
          </div>
          <div className="text-right">
            <span className="text-xs text-gray-400 font-mono block">Week Total Earnings</span>
            <span className="text-xl font-extrabold text-emerald-600">{DateTimeUtils.formatMoney(metrics.weekTotal, currency)}</span>
          </div>
        </div>
      </div>

      {/* Welcome Tips */}
      <div className="rounded-3xl bg-white/30 border border-white/45 p-4 text-xs text-gray-500 font-mono text-center">
        💡 Use <span className="font-bold text-gray-700">Add Entry</span> and <span className="font-bold text-gray-700">Smart Import</span> icons in the top bar for quick entry!
      </div>
    </div>
  );
};
