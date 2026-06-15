package com.paytrack.simple.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.paytrack.simple.data.entity.SettingsEntity
import com.paytrack.simple.data.model.WorkEntryWithDetails
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object Exporter {

    /**
     * Generates a standard CSV string
     */
    fun generateCsvData(entries: List<WorkEntryWithDetails>, currency: String): String {
        val sb = StringBuilder()
        // Headers
        sb.append("Date,Day,Shift 1 Start,Shift 1 End,Shift 2 Start,Shift 2 End,Total Hours,Decimal Hours,Rate,Pay,Misc Description,Misc Amount,Total,Notes\n")

        for (item in entries.sortedBy { it.entry.date }) {
            val date = item.entry.date
            val day = item.entry.dayOfWeek
            
            // Shift 1
            val s1 = item.shifts.getOrNull(0)
            val s1Start = s1?.startTime ?: ""
            val s1End = s1?.endTime ?: ""

            // Shift 2
            val s2 = item.shifts.getOrNull(1)
            val s2Start = s2?.startTime ?: ""
            val s2End = s2?.endTime ?: ""

            // Calculations
            var totalMinutes = 0
            for (shift in item.shifts) {
                val startMin = DateTimeUtils.parseTimeToMinutes(shift.startTime)
                val endMin = DateTimeUtils.parseTimeToMinutes(shift.endTime)
                totalMinutes += DateTimeUtils.calculateDurationMinutes(startMin, endMin)
            }

            val decHours = DateTimeUtils.calculateDecimalHours(totalMinutes, "exact")
            val formattedHrs = DateTimeUtils.formatMinutesToHrsMins(totalMinutes)
            val rate = item.entry.hourlyRate
            val pay = decHours * rate

            // Misc
            val miscDesc = item.miscellaneous.joinToString("; ") { it.description }
            val miscAmount = item.miscellaneous.sumOf { it.amount }

            val total = pay + miscAmount
            val notes = item.entry.notes.replace(",", ";").replace("\n", " ")

            sb.append("$date,$day,$s1Start,$s1End,$s2Start,$s2End,")
            sb.append("\"$formattedHrs\",${DateTimeUtils.formatDecimalHoursDisplay(decHours)},")
            sb.append("$rate,${String.format(Locale.US, "%.2f", pay)},")
            sb.append("\"$miscDesc\",$miscAmount,${String.format(Locale.US, "%.2f", total)},")
            sb.append("\"$notes\"\n")
        }

        return sb.toString()
    }

    /**
     * Generates a Microsoft Excel-compatible CSV by prefixing with the UTF-8 Byte Order Mark (BOM).
     */
    fun generateExcelCsvData(entries: List<WorkEntryWithDetails>, currency: String): ByteArray {
        val csvStr = generateCsvData(entries, currency)
        val bos = ByteArrayOutputStream()
        // UTF-8 BOM
        bos.write(0xEF)
        bos.write(0xBB)
        bos.write(0xBF)
        bos.write(csvStr.toByteArray(Charsets.UTF_8))
        return bos.toByteArray()
    }

    /**
     * Generates a beautifully styled PDF document with a summary and table of earnings.
     * Uses Android's native PdfDocument Canvas API.
     */
    fun generatePdfDocument(
        context: Context,
        entries: List<WorkEntryWithDetails>,
        settings: SettingsEntity,
        fileName: String = "Earnings_Summary.pdf"
    ): File? {
        val pdfDocument = PdfDocument()
        
        // Page specification: A4 Size is 595 x 842 points
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint()
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            isAntiAlias = true
        }

        val headerPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }

        // Draw Title Block
        canvas.drawColor(Color.WHITE)
        
        paint.color = Color.parseColor("#34A853") // Beautiful Green theme
        canvas.drawRect(30f, 30f, 565f, 35f, paint)

        textPaint.apply {
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = Color.parseColor("#202124")
        }
        canvas.drawText("PayTrack Simple Report", 30f, 65f, textPaint)

        textPaint.apply {
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            color = Color.GRAY
        }
        val genDateStr = SimpleDateFormat("EEE, MMM dd, yyyy 'at' hh:mm a", Locale.US).format(Date())
        canvas.drawText("Generated on $genDateStr", 30f, 82f, textPaint)

        // Draw Highlights Panel
        paint.color = Color.parseColor("#F1F3F4")
        canvas.drawRect(30f, 100f, 565f, 160f, paint)

        textPaint.apply {
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = Color.DKGRAY
        }
        canvas.drawText("SUMMARY STATS", 45f, 120f, textPaint)

        // Calculate Totals
        var totalMinutes = 0
        var totalGrossPay = 0.0
        var totalMisc = 0.0
        var normalMinutes = 0
        var aloneMinutes = 0

        for (item in entries) {
            var dayMinutes = 0
            for (sh in item.shifts) {
                val sm = DateTimeUtils.parseTimeToMinutes(sh.startTime)
                val em = DateTimeUtils.parseTimeToMinutes(sh.endTime)
                dayMinutes += DateTimeUtils.calculateDurationMinutes(sm, em)
            }
            totalMinutes += dayMinutes
            if (item.entry.isAlone) {
                aloneMinutes += dayMinutes
            } else {
                normalMinutes += dayMinutes
            }
            
            val dec = DateTimeUtils.calculateDecimalHours(dayMinutes, settings.roundingMethod)
            totalGrossPay += dec * item.entry.hourlyRate
            totalMisc += item.miscellaneous.sumOf { it.amount }
        }

        val totalDecHrs = DateTimeUtils.calculateDecimalHours(totalMinutes, settings.roundingMethod)
        val normalDecHrs = DateTimeUtils.calculateDecimalHours(normalMinutes, settings.roundingMethod)
        val aloneDecHrs = DateTimeUtils.calculateDecimalHours(aloneMinutes, settings.roundingMethod)
        val totalDue = totalGrossPay + totalMisc

        textPaint.apply {
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            color = Color.BLACK
        }
        canvas.drawText("Total Hours: ${DateTimeUtils.formatDecimalHoursDisplay(totalDecHrs)} hrs (${DateTimeUtils.formatMinutesToHrsMins(totalMinutes)})", 45f, 138f, textPaint)
        canvas.drawText("Base Pay: ${DateTimeUtils.formatMoney(totalGrossPay, settings.defaultCurrencySymbol)}", 45f, 150f, textPaint)
        
        canvas.drawText("Misc Total: ${DateTimeUtils.formatMoney(totalMisc, settings.defaultCurrencySymbol)}", 300f, 138f, textPaint)
        canvas.drawText("TOTAL DUE: ${DateTimeUtils.formatMoney(totalDue, settings.defaultCurrencySymbol)}", 300f, 150f, textPaint)

        // Draw Table Header
        val tableYStart = 190f
        paint.color = Color.parseColor("#E8EAED")
        canvas.drawRect(30f, tableYStart, 565f, tableYStart + 24f, paint)

        val colXDate = 35f
        val colXDuration = 120f
        val colXRate = 260f
        val colXPay = 340f
        val colXMisc = 420f
        val colXTotal = 500f

        canvas.drawText("Date/Day", colXDate, tableYStart + 16f, headerPaint)
        canvas.drawText("Work Hours", colXDuration, tableYStart + 16f, headerPaint)
        canvas.drawText("Rate", colXRate, tableYStart + 16f, headerPaint)
        canvas.drawText("Base Pay", colXPay, tableYStart + 16f, headerPaint)
        canvas.drawText("Misc", colXMisc, tableYStart + 16f, headerPaint)
        canvas.drawText("Total Due", colXTotal, tableYStart + 16f, headerPaint)

        // Draw Rows
        var currentY = tableYStart + 24f
        val rowHeight = 20f
        textPaint.textSize = 10f

        for (item in entries.sortedByDescending { it.entry.date }.take(25)) { // Cap at top 25 for safe single page layout
            // Alternating backgrounds
            if (entries.indexOf(item) % 2 == 1) {
                paint.color = Color.parseColor("#F8F9FA")
                canvas.drawRect(30f, currentY, 565f, currentY + rowHeight, paint)
            }

            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            
            // Format Date (e.g. "06/14 Thu")
            val cleanDate = try {
                val dbDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(item.entry.date)
                SimpleDateFormat("MM/dd", Locale.US).format(dbDate ?: Date()) + " " + item.entry.dayOfWeek.take(3)
            } catch (e: Exception) {
                item.entry.date
            }

            canvas.drawText(cleanDate, colXDate, currentY + 14f, textPaint)

            // Duration
            var dayMins = 0
            for (sh in item.shifts) {
                val sm = DateTimeUtils.parseTimeToMinutes(sh.startTime)
                val em = DateTimeUtils.parseTimeToMinutes(sh.endTime)
                dayMins += DateTimeUtils.calculateDurationMinutes(sm, em)
            }
            val dec = DateTimeUtils.calculateDecimalHours(dayMins, settings.roundingMethod)
            canvas.drawText("${DateTimeUtils.formatDecimalHoursDisplay(dec)} hrs", colXDuration, currentY + 14f, textPaint)

            // Rate and type
            val typeStr = if (item.entry.isAlone) " ★" else ""
            canvas.drawText("${DateTimeUtils.formatMoney(item.entry.hourlyRate, settings.defaultCurrencySymbol)}$typeStr", colXRate, currentY + 14f, textPaint)

            // Gross Base Pay
            val gross = dec * item.entry.hourlyRate
            canvas.drawText(DateTimeUtils.formatMoney(gross, settings.defaultCurrencySymbol), colXPay, currentY + 14f, textPaint)

            // Misc
            val misc = item.miscellaneous.sumOf { it.amount }
            canvas.drawText(DateTimeUtils.formatMoney(misc, settings.defaultCurrencySymbol), colXMisc, currentY + 14f, textPaint)

            // Total Due
            canvas.drawText(DateTimeUtils.formatMoney(gross + misc, settings.defaultCurrencySymbol), colXTotal, currentY + 14f, textPaint)

            currentY += rowHeight
        }

        if (entries.size > 25) {
            textPaint.apply {
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
                color = Color.GRAY
            }
            canvas.drawText("* Showing most recent 25 entries in PDF overview.", 35f, currentY + 15f, textPaint)
        }

        // Draw Footer line
        paint.color = Color.LIGHTGRAY
        canvas.drawLine(30f, 800f, 565f, 800f, paint)

        textPaint.apply {
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            color = Color.GRAY
        }
        canvas.drawText("PayTrack Simple - Designed with Compose Local Storage. Star (★) indicates Alone rates apply.", 30f, 815f, textPaint)

        pdfDocument.finishPage(page)

        // Write file to app files directory
        return try {
            val file = File(context.cacheDir, fileName)
            val os = FileOutputStream(file)
            pdfDocument.writeTo(os)
            pdfDocument.close()
            os.close()
            file
        } catch (e: Exception) {
            pdfDocument.close()
            null
        }
    }
}
