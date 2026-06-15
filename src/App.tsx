import { useState, useEffect } from 'react';
import {
  Settings,
  WorkEntryWithDetails,
  Payment,
  ActiveRoute,
  ParsedWorkDay
} from './types';
import { DateTimeUtils } from './utils/dateTime';
import { calculateDashboardMetrics } from './utils/metrics';

// Component Screens Imports
import { DashboardView } from './components/DashboardView';
import { AddWorkEntryView } from './components/AddWorkEntryView';
import { WorkEntryListView } from './components/WorkEntryListView';
import { PaymentsView } from './components/PaymentsView';
import { PayPeriodSummaryView } from './components/PayPeriodSummaryView';
import { SettingsView } from './components/SettingsView';
import { SmartImportView } from './components/SmartImportView';

// Standard Lucide icons
import {
  Home,
  PlusCircle,
  Calendar,
  DollarSign,
  Settings as SettingsIcon,
  BrainCircuit,
  PieChart
} from 'lucide-react';

const STORAGE_KEYS = {
  SETTINGS: 'paytrack_settings',
  ENTRIES: 'paytrack_entries',
  PAYMENTS: 'paytrack_payments',
  SEED_VERSION: 'paytrack_seed_v1'
};

const DEFAULT_SETTINGS: Settings = {
  id: 1,
  normalHourlyRate: 11.0,
  aloneHourlyRate: 15.0,
  defaultCurrencySymbol: '$',
  roundingMethod: 'exact',
  defaultPayPeriodType: 'weekly'
};

export default function App() {
  // 1. Storage & State Management
  const [settings, setSettings] = useState<Settings>(DEFAULT_SETTINGS);
  const [workEntries, setWorkEntries] = useState<WorkEntryWithDetails[]>([]);
  const [payments, setPayments] = useState<Payment[]>([]);
  const [activeRoute, setActiveRoute] = useState<ActiveRoute>('home');
  const [editingEntry, setEditingEntry] = useState<WorkEntryWithDetails | null>(null);

  // Initialize & Seed Database
  useEffect(() => {
    // 1. Get settings
    const savedSettings = localStorage.getItem(STORAGE_KEYS.SETTINGS);
    if (savedSettings) {
      try {
        setSettings(JSON.parse(savedSettings));
      } catch {
        // ignore fallback
      }
    } else {
      localStorage.setItem(STORAGE_KEYS.SETTINGS, JSON.stringify(DEFAULT_SETTINGS));
    }

    // 2. Check for seeding
    const seeded = localStorage.getItem(STORAGE_KEYS.SEED_VERSION);
    let initialEntries: WorkEntryWithDetails[] = [];
    let initialPayments: Payment[] = [];

    if (!seeded) {
      // Create interesting mock seed data representing actual daily logs, split shifts and extra expenses
      const today = new Date();
      const formatOffset = (days: number) => {
        const d = new Date();
        d.setDate(today.getDate() - days);
        const y = d.getFullYear();
        const m = String(d.getMonth() + 1).padStart(2, '0');
        const dayIdx = String(d.getDate()).padStart(2, '0');
        return `${y}-${m}-${dayIdx}`;
      };

      initialEntries = [
        {
          entry: {
            id: 'mock_1',
            date: formatOffset(4),
            dayOfWeek: DateTimeUtils.getDayOfWeek(formatOffset(4)),
            isAlone: false,
            hourlyRate: 11.0,
            notes: 'Completed main warehouse stock sorting'
          },
          shifts: [
            { id: 'sh_1_1', workEntryId: 'mock_1', startTime: '09:00', endTime: '12:00' },
            { id: 'sh_1_2', workEntryId: 'mock_1', startTime: '13:00', endTime: '17:00' }
          ],
          miscellaneous: [
            { id: 'misc_1_1', workEntryId: 'mock_1', description: 'Bag charge & coffee support', amount: 5.50 }
          ]
        },
        {
          entry: {
            id: 'mock_2',
            date: formatOffset(3),
            dayOfWeek: DateTimeUtils.getDayOfWeek(formatOffset(3)),
            isAlone: true,
            hourlyRate: 15.0,
            notes: 'Alone Shift - premium rate applied. Replenishing storefront bags.'
          },
          shifts: [
            { id: 'sh_2_1', workEntryId: 'mock_2', startTime: '18:00', endTime: '22:30' }
          ],
          miscellaneous: []
        },
        {
          entry: {
            id: 'mock_3',
            date: formatOffset(1),
            dayOfWeek: DateTimeUtils.getDayOfWeek(formatOffset(1)),
            isAlone: false,
            hourlyRate: 11.0,
            notes: 'Assisting cashier terminal layout operations.'
          },
          shifts: [
            { id: 'sh_3_1', workEntryId: 'mock_3', startTime: '08:30', endTime: '16:30' }
          ],
          miscellaneous: [
            { id: 'misc_3_1', workEntryId: 'mock_3', description: 'Bought ice & bakery supplies', amount: 12.00 }
          ]
        }
      ];

      initialPayments = [
        {
          id: 'pay_1',
          paymentDate: formatOffset(2),
          payPeriodStartDate: formatOffset(5),
          payPeriodEndDate: formatOffset(2),
          amountPaid: 80.00,
          notes: 'Standard bank direct wage transfer'
        }
      ];

      localStorage.setItem(STORAGE_KEYS.ENTRIES, JSON.stringify(initialEntries));
      localStorage.setItem(STORAGE_KEYS.PAYMENTS, JSON.stringify(initialPayments));
      localStorage.setItem(STORAGE_KEYS.SEED_VERSION, 'true');

      setWorkEntries(initialEntries);
      setPayments(initialPayments);
    } else {
      const savedEntries = localStorage.getItem(STORAGE_KEYS.ENTRIES);
      const savedPayments = localStorage.getItem(STORAGE_KEYS.PAYMENTS);
      if (savedEntries) {
        try {
          setWorkEntries(JSON.parse(savedEntries));
        } catch {
          // empty
        }
      }
      if (savedPayments) {
        try {
          setPayments(JSON.parse(savedPayments));
        } catch {
          // empty
        }
      }
    }
  }, []);

  // Save changes to localStorage helper
  const updateEntriesState = (newEntries: WorkEntryWithDetails[]) => {
    setWorkEntries(newEntries);
    localStorage.setItem(STORAGE_KEYS.ENTRIES, JSON.stringify(newEntries));
  };

  const updatePaymentsState = (newPayments: Payment[]) => {
    setPayments(newPayments);
    localStorage.setItem(STORAGE_KEYS.PAYMENTS, JSON.stringify(newPayments));
  };

  // 2. Action handlers
  const handleSaveSettings = (updated: Settings) => {
    setSettings(updated);
    localStorage.setItem(STORAGE_KEYS.SETTINGS, JSON.stringify(updated));
  };

  const handleSaveWorkEntry = (
    date: string,
    isAlone: boolean,
    hourlyRate: number,
    notes: string,
    shifts: { startTime: string; endTime: string }[],
    miscellaneous: { description: string; amount: number }[]
  ) => {
    const entryId = editingEntry ? editingEntry.entry.id : `entry_${Date.now()}`;
    const dayOfWeek = DateTimeUtils.getDayOfWeek(date);

    const updatedEntry: WorkEntryWithDetails = {
      entry: {
        id: entryId,
        date,
        dayOfWeek,
        isAlone,
        hourlyRate,
        notes
      },
      shifts: shifts.map((sh, idx) => ({
        id: `shift_${entryId}_${idx}`,
        workEntryId: entryId,
        startTime: sh.startTime,
        endTime: sh.endTime
      })),
      miscellaneous: miscellaneous.map((m, idx) => ({
        id: `misc_${entryId}_${idx}`,
        workEntryId: entryId,
        description: m.description,
        amount: m.amount
      }))
    };

    let updatedList: WorkEntryWithDetails[];
    if (editingEntry) {
      updatedList = workEntries.map(item => item.entry.id === entryId ? updatedEntry : item);
    } else {
      updatedList = [...workEntries, updatedEntry];
    }

    updateEntriesState(updatedList);
    setEditingEntry(null);
    setActiveRoute('entries');
  };

  const handleDeleteWorkEntry = (id: string) => {
    const confirmDelete = window.confirm('Are you sure you want to delete this work entry?');
    if (confirmDelete) {
      const filtered = workEntries.filter(item => item.entry.id !== id);
      updateEntriesState(filtered);
    }
  };

  const handleAddPayment = (
    paymentDate: string,
    startDate: string,
    endDate: string,
    amount: number,
    notes: string
  ) => {
    const newPayment: Payment = {
      id: `pay_${Date.now()}`,
      paymentDate,
      payPeriodStartDate: startDate,
      payPeriodEndDate: endDate,
      amountPaid: amount,
      notes
    };
    updatePaymentsState([...payments, newPayment]);
  };

  const handleDeletePayment = (id: string) => {
    const confirmDelete = window.confirm('Are you sure you want to delete this payment receipt?');
    if (confirmDelete) {
      const filtered = payments.filter(p => p.id !== id);
      updatePaymentsState(filtered);
    }
  };

  const handleImportSmartBulk = (validParsedDays: ParsedWorkDay[]) => {
    const newAddedEntries: WorkEntryWithDetails[] = validParsedDays.map((day, idx) => {
      const entryId = `imported_${Date.now()}_${idx}`;
      return {
        entry: {
          id: entryId,
          date: day.date,
          dayOfWeek: day.dayOfWeek,
          isAlone: day.isAlone,
          hourlyRate: day.isAlone ? settings.aloneHourlyRate : settings.normalHourlyRate,
          notes: day.notes || 'Smart notes bulk imported entry.'
        },
        shifts: day.shifts.map((sh, sidx) => ({
          id: `shift_${entryId}_${sidx}`,
          workEntryId: entryId,
          startTime: sh.startTime,
          endTime: sh.endTime
        })),
        miscellaneous: []
      };
    });

    updateEntriesState([...workEntries, ...newAddedEntries]);
  };

  // Compute live statistics helper
  const metrics = calculateDashboardMetrics(workEntries, payments, settings);

  // 3. Render routing container
  const renderActiveScreen = () => {
    switch (activeRoute) {
      case 'home':
        return (
          <DashboardView
            metrics={metrics}
            settings={settings}
            onNavigate={(route: ActiveRoute) => setActiveRoute(route)}
          />
        );
      case 'add_entry':
        return (
          <AddWorkEntryView
            settings={settings}
            editingEntry={editingEntry}
            onSave={handleSaveWorkEntry}
            onCancel={() => {
              setEditingEntry(null);
              setActiveRoute('entries');
            }}
          />
        );
      case 'entries':
        return (
          <WorkEntryListView
            entries={workEntries}
            settings={settings}
            onEdit={(entry) => {
              setEditingEntry(entry);
              setActiveRoute('add_entry');
            }}
            onDelete={handleDeleteWorkEntry}
          />
        );
      case 'payments':
        return (
          <PaymentsView
            payments={payments}
            workEntries={workEntries}
            settings={settings}
            onAddPayment={handleAddPayment}
            onDeletePayment={handleDeletePayment}
          />
        );
      case 'settings':
        return (
          <SettingsView
            settings={settings}
            onSaveSettings={handleSaveSettings}
          />
        );
      case 'summary':
        return (
          <PayPeriodSummaryView
            workEntries={workEntries}
            settings={settings}
          />
        );
      case 'smart_import':
        return (
          <SmartImportView
            settings={settings}
            onImportBulk={handleImportSmartBulk}
            onDone={() => setActiveRoute('entries')}
          />
        );
      default:
        return <div className="text-gray-500 font-mono text-center my-10">404 View missing</div>;
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 text-gray-800 flex flex-col items-center">
      {/* Background ambient decorative shapes for the glassmorphic feeling */}
      <div className="fixed inset-0 pointer-events-none overflow-hidden z-0">
        <div className="absolute top-[-20%] left-[-10%] w-[60%] h-[50%] rounded-full bg-blue-200/50 blur-[130px]" />
        <div className="absolute bottom-[10%] right-[-10%] w-[50%] h-[60%] rounded-full bg-orange-100/60 blur-[120px]" />
        <div className="absolute top-[40%] right-[20%] w-[35%] h-[40%] rounded-full bg-purple-100/40 blur-[110px]" />
      </div>

      {/* Primary Layout Wrapper */}
      <div className="w-full max-w-md bg-white/20 min-h-screen flex flex-col relative z-10 border-x border-gray-100 shadow-xl backdrop-blur-[2px]">
        
        {/* Top Status and Feature Header */}
        <header className="sticky top-0 bg-white/80 backdrop-blur-md border-b border-gray-100 p-4 flex justify-between items-center z-20">
          <div className="flex items-center gap-2">
            <span className="w-8 h-8 rounded-xl bg-gradient-to-tr from-blue-600 to-indigo-500 flex items-center justify-center text-white text-sm font-black font-sans shadow-md">
              P
            </span>
            <div>
              <span className="text-sm font-black text-gray-900 tracking-tight font-sans block leading-none">PayTrack Simple</span>
              <span className="text-[9px] text-gray-400 font-mono">WORKSPACE APP PREVIEW</span>
            </div>
          </div>

          <div className="flex items-center gap-2">
            {/* Quick Smart import icon trigger */}
            <button
              onClick={() => setActiveRoute('smart_import')}
              title="Smart Notes Parser"
              className={`p-2 rounded-xl border transition ${
                activeRoute === 'smart_import' ? 'bg-blue-50 text-blue-600 border-blue-200' : 'bg-gray-50 text-gray-500 border-gray-100 hover:bg-gray-100'
              }`}
            >
              <BrainCircuit className="w-4 h-4" />
            </button>
            {/* Quick Add log action icon trigger */}
            <button
              onClick={() => {
                setEditingEntry(null);
                setActiveRoute('add_entry');
              }}
              title="Add Work Log"
              className={`p-2 rounded-xl border transition ${
                activeRoute === 'add_entry' && !editingEntry ? 'bg-blue-50 text-blue-600 border-blue-200' : 'bg-blue-600 text-white border-blue-700 hover:bg-blue-700'
              }`}
            >
              <PlusCircle className="w-4 h-4" />
            </button>
          </div>
        </header>

        {/* Core Main Viewport containing current screen template */}
        <main className="flex-1 p-4 overflow-y-auto">
          {renderActiveScreen()}
        </main>

        {/* Global Bottom Navigation bar */}
        <nav className="fixed bottom-0 left-1/2 -translate-x-1/2 w-full max-w-md bg-white/95 backdrop-blur-md border-t border-gray-100 px-2 py-3 flex justify-around items-center z-30 shadow-2xl rounded-t-3xl">
          {/* Dashboard */}
          <button
            onClick={() => setActiveRoute('home')}
            className={`flex flex-col items-center gap-1 transition ${
              activeRoute === 'home' ? 'text-blue-600 font-extraboldScale' : 'text-gray-400 hover:text-gray-600'
            }`}
          >
            <Home className="w-5 h-5" />
            <span className="text-[10px] uppercase font-mono font-black tracking-wider">Home</span>
          </button>

          {/* Work logs */}
          <button
            onClick={() => setActiveRoute('entries')}
            className={`flex flex-col items-center gap-1 transition ${
              activeRoute === 'entries' ? 'text-blue-600 font-extraboldScale' : 'text-gray-400 hover:text-gray-600'
            }`}
          >
            <Calendar className="w-5 h-5" />
            <span className="text-[10px] uppercase font-mono font-black tracking-wider font-bold">Logs</span>
          </button>

          {/* Calculator Range summary */}
          <button
            onClick={() => setActiveRoute('summary')}
            className={`flex flex-col items-center gap-1 transition ${
              activeRoute === 'summary' ? 'text-blue-600 font-extraboldScale' : 'text-gray-400 hover:text-gray-600'
            }`}
          >
            <PieChart className="w-5 h-5" />
            <span className="text-[10px] uppercase font-mono font-black tracking-wider font-bold">Calc</span>
          </button>

          {/* Payments tracker */}
          <button
            onClick={() => setActiveRoute('payments')}
            className={`flex flex-col items-center gap-1 transition ${
              activeRoute === 'payments' ? 'text-blue-600 font-extraboldScale' : 'text-gray-400 hover:text-gray-600'
            }`}
          >
            <DollarSign className="w-5 h-5" />
            <span className="text-[10px] uppercase font-mono font-black tracking-wider">Wages</span>
          </button>

          {/* Settings */}
          <button
            onClick={() => setActiveRoute('settings')}
            className={`flex flex-col items-center gap-1 transition ${
              activeRoute === 'settings' ? 'text-blue-600 font-extraboldScale' : 'text-gray-400 hover:text-gray-600'
            }`}
          >
            <SettingsIcon className="w-5 h-5" />
            <span className="text-[10px] uppercase font-mono font-black tracking-wider">Setup</span>
          </button>
        </nav>

      </div>
    </div>
  );
}
