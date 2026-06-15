export interface Settings {
  id: number;
  normalHourlyRate: number;
  aloneHourlyRate: number;
  defaultCurrencySymbol: string;
  roundingMethod: 'exact' | '2_decimals' | '15_minutes';
  defaultPayPeriodType: 'weekly' | 'biweekly' | 'custom';
}

export interface Shift {
  id: string; // generate standard client-side uuid or timestamp-rand
  workEntryId: string;
  startTime: string; // HH:MM
  endTime: string; // HH:MM
}

export interface MiscellaneousExpense {
  id: string;
  workEntryId: string;
  description: string;
  amount: number;
}

export interface WorkEntry {
  id: string;
  date: string; // YYYY-MM-DD
  dayOfWeek: string;
  isAlone: boolean;
  hourlyRate: number;
  notes: string;
}

export interface WorkEntryWithDetails {
  entry: WorkEntry;
  shifts: Shift[];
  miscellaneous: MiscellaneousExpense[];
}

export interface Payment {
  id: string;
  paymentDate: string; // YYYY-MM-DD
  payPeriodStartDate: string; // YYYY-MM-DD
  payPeriodEndDate: string; // YYYY-MM-DD
  amountPaid: number;
  notes: string;
}

export interface ParsedShift {
  startTime: string;
  displayStartTime: string;
  endTime: string;
  displayEndTime: string;
  isValid: boolean;
}

export interface ParsedWorkDay {
  date: string;
  dayOfWeek: string;
  shifts: ParsedShift[];
  isAlone: boolean;
  notes: string;
  isUncertain: boolean;
  errorMessage: string;
  originalLine: string;
}

export interface DashboardMetrics {
  grossPay: number;
  miscellaneousAmount: number;
  totalPaid: number;
  remainingDue: number;
  totalHours: number;
  normalHours: number;
  aloneHours: number;
  payPeriodLabel: string;
  payPeriodHours: number;
  payPeriodTotal: number;
  weekHours: number;
  weekTotal: number;
}

export type ActiveRoute = 'home' | 'add_entry' | 'entries' | 'payments' | 'settings' | 'smart_import' | 'summary';
