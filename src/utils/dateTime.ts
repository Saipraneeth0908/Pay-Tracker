export const DateTimeUtils = {
  getCurrentDateStr(): string {
    const d = new Date();
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  },

  getDayOfWeek(dateStr: string): string {
    try {
      if (!dateStr) return '';
      const [year, month, day] = dateStr.split('-').map(Number);
      const date = new Date(year, month - 1, day);
      return date.toLocaleDateString('en-US', { weekday: 'long' });
    } catch {
      return '';
    }
  },

  formatDisplayDate(dateStr: string): string {
    try {
      if (!dateStr) return '';
      const [year, month, day] = dateStr.split('-').map(Number);
      const date = new Date(year, month - 1, day);
      return date.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: '2-digit', year: 'numeric' });
    } catch {
      return dateStr;
    }
  },

  formatMinutesToHrsMins(totalMinutes: number): string {
    const hrs = Math.floor(totalMinutes / 60);
    const mins = totalMinutes % 60;
    if (hrs > 0) {
      return mins > 0 ? `${hrs} hrs ${mins} min` : `${hrs} hrs`;
    }
    return `${mins} min`;
  },

  parseTimeToMinutes(timeStr: string): number {
    const cleanTime = timeStr.trim().toLowerCase();
    if (!cleanTime) return -1;

    try {
      const isPm = cleanTime.includes('pm');
      const isAm = cleanTime.includes('am');
      const baseTime = cleanTime.replace('am', '').replace('pm', '').trim();

      const parts = baseTime.split(':');
      let hour = 0;
      let minute = 0;

      if (parts.length === 1) {
        hour = parseInt(parts[0], 10);
        if (isNaN(hour)) return -1;
        minute = 0;
      } else if (parts.length >= 2) {
        hour = parseInt(parts[0], 10);
        minute = parseInt(parts[1], 10);
        if (isNaN(hour) || isNaN(minute)) return -1;
      }

      if (isPm && hour < 12) {
        hour += 12;
      } else if (isAm && hour === 12) {
        hour = 0;
      }

      if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
        return -1;
      }

      return hour * 60 + minute;
    } catch {
      return -1;
    }
  },

  calculateDurationMinutes(startMinutes: number, endMinutes: number): number {
    if (startMinutes < 0 || endMinutes < 0) return 0;
    if (endMinutes >= startMinutes) {
      return endMinutes - startMinutes;
    } else {
      // Crossed midnight
      return (1440 - startMinutes) + endMinutes;
    }
  },

  calculateDecimalHours(totalMinutes: number, roundingMethod: 'exact' | '2_decimals' | '15_minutes'): number {
    const rawHours = totalMinutes / 60.0;
    switch (roundingMethod) {
      case '15_minutes': {
        return Math.round(rawHours * 4.0) / 4.0;
      }
      case '2_decimals': {
        return Math.round(rawHours * 100.0) / 100.0;
      }
      default: {
        return rawHours;
      }
    }
  },

  formatDecimalHoursDisplay(decimalHours: number): string {
    return decimalHours.toFixed(2);
  },

  formatMoney(amount: number, currency: string): string {
    return `${currency}${amount.toFixed(2)}`;
  },

  getStartOfWeekDate(dateStr: string): string {
    // Mon - Sun range. Mon is first.
    try {
      const [year, month, day] = dateStr.split('-').map(Number);
      const date = new Date(year, month - 1, day);
      const currentDay = date.getDay(); // Sun:0, Mon:1, etc
      const distance = currentDay === 0 ? -6 : 1 - currentDay; // Distance to Monday
      
      const monDate = new Date(date);
      monDate.setDate(date.getDate() + distance);
      
      const monYear = monDate.getFullYear();
      const monMonth = String(monDate.getMonth() + 1).padStart(2, '0');
      const monDay = String(monDate.getDate()).padStart(2, '0');
      return `${monYear}-${monMonth}-${monDay}`;
    } catch {
      return dateStr;
    }
  },

  getEndOfWeekDate(dateStr: string): string {
    try {
      const start = this.getStartOfWeekDate(dateStr);
      const [year, month, day] = start.split('-').map(Number);
      const date = new Date(year, month - 1, day);
      date.setDate(date.getDate() + 6); // Add 6 days to get Sunday
      
      const sunYear = date.getFullYear();
      const sunMonth = String(date.getMonth() + 1).padStart(2, '0');
      const sunDay = String(date.getDate()).padStart(2, '0');
      return `${sunYear}-${sunMonth}-${sunDay}`;
    } catch {
      return dateStr;
    }
  }
};
