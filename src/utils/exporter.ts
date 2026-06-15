import { WorkEntryWithDetails } from '../types';
import { DateTimeUtils } from './dateTime';

export const Exporter = {
  generateCsvData(entries: WorkEntryWithDetails[], currency: string): string {
    const headers = [
      'Date',
      'Day',
      'Shift 1 Start',
      'Shift 1 End',
      'Shift 2 Start',
      'Shift 2 End',
      'Total Hours Descr',
      'Decimal Hours',
      'Rate',
      'Pay',
      'Misc Description',
      'Misc Amount',
      'Total',
      'Notes'
    ];
    
    let csvStr = headers.join(',') + '\n';

    const sorted = [...entries].sort((a, b) => a.entry.date.localeCompare(b.entry.date));

    for (const item of sorted) {
      const date = item.entry.date;
      const day = item.entry.dayOfWeek;

      // Shift 1
      const s1 = item.shifts[0];
      const s1Start = s1 ? s1.startTime : '';
      const s1End = s1 ? s1.endTime : '';

      // Shift 2
      const s2 = item.shifts[1];
      const s2Start = s2 ? s2.startTime : '';
      const s2End = s2 ? s2.endTime : '';

      // Calculations
      let totalMinutes = 0;
      for (const shift of item.shifts) {
        const startMin = DateTimeUtils.parseTimeToMinutes(shift.startTime);
        const endMin = DateTimeUtils.parseTimeToMinutes(shift.endTime);
        totalMinutes += DateTimeUtils.calculateDurationMinutes(startMin, endMin);
      }

      const decHours = DateTimeUtils.calculateDecimalHours(totalMinutes, 'exact');
      const formattedHrs = DateTimeUtils.formatMinutesToHrsMins(totalMinutes);
      const rate = item.entry.hourlyRate;
      const pay = decHours * rate;

      // Misc
      const miscDesc = item.miscellaneous.map(m => m.description).join('; ');
      const miscAmount = item.miscellaneous.reduce((acc, curr) => acc + curr.amount, 0);

      const total = pay + miscAmount;
      const notes = item.entry.notes.replace(/,/g, ';').replace(/\n/g, ' ');

      const row = [
        date,
        day,
        s1Start,
        s1End,
        s2Start,
        s2End,
        `"${formattedHrs}"`,
        decHours.toFixed(2),
        rate.toFixed(2),
        pay.toFixed(2),
        `"${miscDesc}"`,
        miscAmount.toFixed(2),
        total.toFixed(2),
        `"${notes}"`
      ];

      csvStr += row.join(',') + '\n';
    }

    return csvStr;
  },

  downloadExcelCsv(entries: WorkEntryWithDetails[], currency: string, fileName: string = 'Wages_Summary.csv') {
    const csvContent = this.generateCsvData(entries, currency);
    const BOM = '\uFEFF'; // Excel UTF-8 BOM
    const blob = new Blob([BOM + csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', fileName);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  }
};
