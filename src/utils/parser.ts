import { ParsedWorkDay, ParsedShift } from '../types';
import { DateTimeUtils } from './dateTime';

export const SmartParser = {
  parseRawText(text: string): ParsedWorkDay[] {
    const lines = text.split('\n');
    const results: ParsedWorkDay[] = [];
    
    let currentDayName: string | null = null;
    let currentDateNum: number | null = null;

    for (const rawLine of lines) {
      const line = rawLine.trim();
      if (!line) continue;

      try {
        const parsed = this.parseLine(line, currentDayName, currentDateNum);
        results.push(parsed);
        
        if (!parsed.isUncertain) {
          currentDayName = parsed.dayOfWeek;
          const lastPart = parsed.date.split('-').pop();
          currentDateNum = lastPart ? parseInt(lastPart, 10) : null;
        }
      } catch (e: any) {
        results.push({
          date: DateTimeUtils.getCurrentDateStr(),
          dayOfWeek: '',
          shifts: [],
          isAlone: false,
          notes: '',
          isUncertain: true,
          errorMessage: `Unexpected error parsing line: ${e.message || String(e)}`,
          originalLine: line
        });
      }
    }
    return results;
  },

  parseLine(line: string, contextDay: string | null, contextDateNum: number | null): ParsedWorkDay {
    let cleanLine = line.toLowerCase();

    // 1. Alone check
    const isAlone = cleanLine.includes('alone');
    if (isAlone) {
      cleanLine = cleanLine.replace('alone', '').trim();
    }

    // 2. Split by colon if present
    const hasColon = cleanLine.includes(':');
    let dateSegment = '';
    let timeSegment = '';

    if (hasColon) {
      const colonIndex = cleanLine.indexOf(':');
      dateSegment = cleanLine.substring(0, colonIndex).trim();
      timeSegment = cleanLine.substring(colonIndex + 1).trim();
    } else {
      const daysOfWeekPattern = ['thursday', 'friday', 'saturday', 'sunday', 'monday', 'tuesday', 'wednesday'];
      let matchedDay: string | null = null;
      for (const day of daysOfWeekPattern) {
        if (cleanLine.startsWith(day)) {
          matchedDay = day;
          break;
        }
      }

      if (matchedDay !== null) {
        const dayIdx = cleanLine.indexOf(matchedDay);
        // Take day name and some potential characters like '14th' or spaces, roughly 10 chars
        const segmentEnd = Math.min(cleanLine.length, dayIdx + matchedDay.length + 10);
        dateSegment = cleanLine.substring(0, segmentEnd).trim();
        timeSegment = cleanLine.substring(segmentEnd).trim();
      } else {
        dateSegment = '';
        timeSegment = cleanLine;
      }
    }

    // 3. Parse date and day of week
    const { parsedDate, parsedDayName, dateUncertain } = this.parseDateAndDay(dateSegment, contextDay, contextDateNum);

    // 4. Parse shifts from time segment
    const parsedShifts: ParsedShift[] = [];
    let shiftsUncertain = false;
    let errMsg = '';

    // Split shift ranges by "+"
    const shiftTokens = timeSegment.split('+');
    for (const token of shiftTokens) {
      const cleanToken = token.trim();
      if (!cleanToken) continue;

      // Match separators like " - ", " to ", "-", "—"
      const rangeParts = cleanToken.split(/\s*-\s*|\s+to\s+|-|—/);
      if (rangeParts.length !== 2) {
        shiftsUncertain = true;
        errMsg = `Could not identify start and end times in '${cleanToken}'`;
        break;
      }

      const startRaw = rangeParts[0].trim();
      const endRaw = rangeParts[1].trim();

      const startMin = DateTimeUtils.parseTimeToMinutes(startRaw);
      const endMin = DateTimeUtils.parseTimeToMinutes(endRaw);

      if (startMin === -1 || endMin === -1) {
        shiftsUncertain = true;
        errMsg = `Could not parse times in '${cleanToken}' (start: '${startRaw}', end: '${endRaw}')`;
        break;
      }

      const displayStart = this.formatMinutesToDisplay(startMin);
      const displayEnd = this.formatMinutesToDisplay(endMin);

      const hhStart = `${String(Math.floor(startMin / 60)).padStart(2, '0')}:${String(startMin % 60).padStart(2, '0')}`;
      const hhEnd = `${String(Math.floor(endMin / 60)).padStart(2, '0')}:${String(endMin % 60).padStart(2, '0')}`;

      parsedShifts.push({
        startTime: hhStart,
        displayStartTime: displayStart,
        endTime: hhEnd,
        displayEndTime: displayEnd,
        isValid: true
      });
    }

    if (parsedShifts.length === 0 && !shiftsUncertain) {
      shiftsUncertain = true;
      errMsg = 'No time ranges found on this line';
    }

    const isUncertain = dateUncertain || shiftsUncertain;

    return {
      date: parsedDate,
      dayOfWeek: parsedDayName,
      shifts: parsedShifts,
      isAlone,
      notes: isAlone ? "Parsed automatically as 'Alone Shift'." : '',
      isUncertain,
      errorMessage: errMsg,
      originalLine: line
    };
  },

  parseDateAndDay(segment: string, contextDay: string | null, contextDateNum: number | null): { parsedDate: string; parsedDayName: string; dateUncertain: boolean } {
    const calendar = new Date();
    const currentYear = calendar.getFullYear();
    const currentMonth = calendar.getMonth(); // 0-indexed

    let dateNum: number | null = null;
    let dayName: string | null = null;
    let dateUncertain = false;

    if (segment) {
      // Find numbers for date
      const match = segment.match(/\d+/);
      if (match) {
        dateNum = parseInt(match[0], 10);
      }

      // Find Day of Week
      const days = ['sunday', 'monday', 'tuesday', 'wednesday', 'thursday', 'friday', 'saturday'];
      for (const d of days) {
        if (segment.includes(d)) {
          dayName = d.charAt(0).toUpperCase() + d.slice(1);
          break;
        }
      }
    }

    if (dateNum === null) {
      if (contextDateNum !== null) {
        dateNum = contextDateNum;
      } else {
        dateNum = calendar.getDate();
        dateUncertain = true;
      }
    }

    if (dayName === null) {
      if (contextDay !== null) {
        dayName = contextDay;
      } else {
        const tempCal = new Date(currentYear, currentMonth, dateNum);
        dayName = tempCal.toLocaleDateString('en-US', { weekday: 'long' });
      }
    }

    // Construct valid date
    const targetCal = new Date(currentYear, currentMonth, dateNum);
    // Safety check for month wrap
    const targetYear = targetCal.getFullYear();
    const targetMonth = String(targetCal.getMonth() + 1).padStart(2, '0');
    const targetDay = String(targetCal.getDate()).padStart(2, '0');
    const parsedDate = `${targetYear}-${targetMonth}-${targetDay}`;

    return { parsedDate, parsedDayName: dayName, dateUncertain };
  },

  formatMinutesToDisplay(minutes: number): string {
    let hours = Math.floor(minutes / 60);
    const mins = minutes % 60;
    const amPm = hours >= 12 ? 'PM' : 'AM';

    if (hours > 12) {
      hours -= 12;
    } else if (hours === 0) {
      hours = 12;
    }

    if (mins > 0) {
      return `${hours}:${String(mins).padStart(2, '0')} ${amPm}`;
    } else {
      return `${hours} ${amPm}`;
    }
  }
};
