import { WorkEntryWithDetails, Payment, Settings, DashboardMetrics } from '../types';
import { DateTimeUtils } from './dateTime';

export function calculateDashboardMetrics(
  entries: WorkEntryWithDetails[],
  payments: Payment[],
  settings: Settings
): DashboardMetrics {
  let totalMinutes = 0;
  let totalNormalMinutes = 0;
  let totalAloneMinutes = 0;
  let grossPay = 0;
  let totalMisc = 0;

  // Determine current week range
  const now = DateTimeUtils.getCurrentDateStr();
  const weekStart = DateTimeUtils.getStartOfWeekDate(now);
  const weekEnd = DateTimeUtils.getEndOfWeekDate(now);

  let thisWeekGross = 0;
  let thisWeekHours = 0;

  // Determine pay period limits based on settings
  let currentPeriodStart = '';
  let currentPeriodEnd = '';

  const d = new Date();
  const year = d.getFullYear();
  const month = d.getMonth(); // 0-indexed

  if (settings.defaultPayPeriodType === 'weekly') {
    currentPeriodStart = weekStart;
    currentPeriodEnd = weekEnd;
  } else if (settings.defaultPayPeriodType === 'biweekly') {
    const dayOfMonth = d.getDate();
    if (dayOfMonth <= 15) {
      currentPeriodStart = `${year}-${String(month + 1).padStart(2, '0')}-01`;
      currentPeriodEnd = `${year}-${String(month + 1).padStart(2, '0')}-15`;
    } else {
      currentPeriodStart = `${year}-${String(month + 1).padStart(2, '0')}-16`;
      const lastDayOfM = new Date(year, month + 1, 0).getDate();
      currentPeriodEnd = `${year}-${String(month + 1).padStart(2, '0')}-${String(lastDayOfM).padStart(2, '0')}`;
    }
  } else {
    // default custom to current month limits
    currentPeriodStart = `${year}-${String(month + 1).padStart(2, '0')}-01`;
    const lastDayOfM = new Date(year, month + 1, 0).getDate();
    currentPeriodEnd = `${year}-${String(month + 1).padStart(2, '0')}-${String(lastDayOfM).padStart(2, '0')}`;
  }

  let payPeriodGross = 0;
  let payPeriodHours = 0;

  for (const item of entries) {
    let dayMinutes = 0;
    for (const sh of item.shifts) {
      const sm = DateTimeUtils.parseTimeToMinutes(sh.startTime);
      const em = DateTimeUtils.parseTimeToMinutes(sh.endTime);
      dayMinutes += DateTimeUtils.calculateDurationMinutes(sm, em);
    }

    totalMinutes += dayMinutes;
    if (item.entry.isAlone) {
      totalAloneMinutes += dayMinutes;
    } else {
      totalNormalMinutes += dayMinutes;
    }

    const dec = DateTimeUtils.calculateDecimalHours(dayMinutes, settings.roundingMethod);
    const baseDayPay = dec * item.entry.hourlyRate;
    grossPay += baseDayPay;
    
    const dayMiscSum = item.miscellaneous.reduce((acc, curr) => acc + curr.amount, 0);
    totalMisc += dayMiscSum;

    // Check if within "this week"
    if (item.entry.date >= weekStart && item.entry.date <= weekEnd) {
      thisWeekGross += baseDayPay + dayMiscSum;
      thisWeekHours += dec;
    }

    // Check if within "current pay period"
    if (item.entry.date >= currentPeriodStart && item.entry.date <= currentPeriodEnd) {
      payPeriodGross += baseDayPay + dayMiscSum;
      payPeriodHours += dec;
    }
  }

  const totalAmountPaid = payments.reduce((acc, curr) => acc + curr.amountPaid, 0);
  const grandTotalEarnings = grossPay + totalMisc;
  const remainingDue = grandTotalEarnings - totalAmountPaid;

  // Compute nice display label for current period
  let payPeriodLabel = '';
  try {
    const startStr = DateTimeUtils.formatDisplayDate(currentPeriodStart);
    const endStr = DateTimeUtils.formatDisplayDate(currentPeriodEnd);
    const startPart = startStr.includes(',') ? startStr.split(',')[1]?.trim() ?? '' : startStr;
    const endPart = endStr.includes(',') ? endStr.split(',')[1]?.trim() ?? '' : endStr;
    payPeriodLabel = `${startPart} - ${endPart}`;
  } catch {
    payPeriodLabel = `${currentPeriodStart} to ${currentPeriodEnd}`;
  }

  return {
    totalHours: DateTimeUtils.calculateDecimalHours(totalMinutes, settings.roundingMethod),
    normalHours: DateTimeUtils.calculateDecimalHours(totalNormalMinutes, settings.roundingMethod),
    aloneHours: DateTimeUtils.calculateDecimalHours(totalAloneMinutes, settings.roundingMethod),
    grossPay,
    miscellaneousAmount: totalMisc,
    totalPaid: totalAmountPaid,
    remainingDue,
    weekHours: thisWeekHours,
    weekTotal: thisWeekGross,
    payPeriodHours,
    payPeriodTotal: payPeriodGross,
    payPeriodLabel
  };
}
