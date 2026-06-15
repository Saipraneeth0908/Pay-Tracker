package com.paytrack.simple.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paytrack.simple.data.model.WorkEntryWithDetails
import com.paytrack.simple.ui.theme.PineGreen
import com.paytrack.simple.ui.theme.RoyalBlue
import com.paytrack.simple.ui.theme.AlertCrimson
import com.paytrack.simple.ui.theme.GoldenRod
import com.paytrack.simple.ui.theme.MysticPurple
import com.paytrack.simple.util.DateTimeUtils
import com.paytrack.simple.util.Exporter
import com.paytrack.simple.ui.viewmodel.PayTrackViewModel
import java.io.File
import java.io.FileOutputStream
import java.util.*
import androidx.compose.foundation.BorderStroke

@Composable
fun PayPeriodSummaryScreen(viewModel: PayTrackViewModel) {
    val context = LocalContext.current
    val allEntries by viewModel.allWorkEntries.collectAsState()
    val payments by viewModel.allPayments.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val currency = settings.defaultCurrencySymbol

    var startLimit by remember { mutableStateOf(DateTimeUtils.getCurrentDateStr()) }
    var endLimit by remember { mutableStateOf(DateTimeUtils.getCurrentDateStr()) }

    // Synchronize filtering to view model custom range
    LaunchedEffect(startLimit, endLimit) {
        viewModel.setCustomPeriodRange(startLimit, endLimit)
    }

    // Filter payments in span
    val filteredPayments = payments.filter {
        it.paymentDate in startLimit..endLimit ||
        (it.payPeriodStartDate <= endLimit && it.payPeriodEndDate >= startLimit)
    }

    // Filter work entries in span
    val periodEntries = allEntries.filter { it.entry.date in startLimit..endLimit }.sortedBy { it.entry.date }

    // Run custom calculations
    var totalMinutes = 0
    var normalMinutes = 0
    var aloneMinutes = 0
    var grossPayBase = 0.0
    var totalMisc = 0.0

    for (item in periodEntries) {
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
        grossPayBase += dec * item.entry.hourlyRate
        totalMisc += item.miscellaneous.sumOf { it.amount }
    }

    val totalDecHrs = DateTimeUtils.calculateDecimalHours(totalMinutes, settings.roundingMethod)
    val normalDecHrs = DateTimeUtils.calculateDecimalHours(normalMinutes, settings.roundingMethod)
    val aloneDecHrs = DateTimeUtils.calculateDecimalHours(aloneMinutes, settings.roundingMethod)

    val totalDue = grossPayBase + totalMisc
    val amountPaid = filteredPayments.sumOf { it.amountPaid }
    val remainingDue = totalDue - amountPaid

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Custom Pay Period",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        // Date selection board
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "SELECT RANGE LIMITS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                
                DatePickerItem(label = "Start Date Limit:", dateStr = startLimit) { startLimit = it }
                DatePickerItem(label = "End Date Limit:", dateStr = endLimit) { endLimit = it }
            }
        }

        // Summary Calculations Board
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "SPAN COMPUTATION METRICS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )

                // Large remaining balance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Unpaid Due in Period", fontSize = 13.sp, color = Color.Gray)
                        val dueColor = if (remainingDue > 0) AlertCrimson else PineGreen
                        Text(
                            text = String.format(Locale.US, "%s%.2f", currency, remainingDue),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = dueColor
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(PineGreen.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Paid Span: " + String.format(Locale.US, "%s%.2f", currency, amountPaid),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PineGreen
                        )
                    }
                }

                Divider(color = Color.LightGray.copy(alpha = 0.5f), thickness = 1.dp)

                // Detailed metrics breakdown
                MetricRow(label = "Total Hours Worked (Span)", value = "${DateTimeUtils.formatDecimalHoursDisplay(totalDecHrs)} hrs (${DateTimeUtils.formatMinutesToHrsMins(totalMinutes)})")
                MetricRow(label = "• Normal shift hours", value = "${DateTimeUtils.formatDecimalHoursDisplay(normalDecHrs)} hrs")
                MetricRow(label = "• Alone shift hours", value = "${DateTimeUtils.formatDecimalHoursDisplay(aloneDecHrs)} hrs")
                
                Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 0.5.dp)

                MetricRow(label = "Total Work Base Pay", value = String.format(Locale.US, "%s%.2f", currency, grossPayBase))
                MetricRow(label = "Total Miscellaneous items", value = String.format(Locale.US, "%s%.2f", currency, totalMisc))
                
                Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 0.5.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "TOTAL DUE (GROSS + EXPENSES):", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = String.format(Locale.US, "%s%.2f", currency, totalDue),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = RoyalBlue
                    )
                }
            }
        }

        // Export range button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    val file = Exporter.generatePdfDocument(context, periodEntries, settings, "Period_Report.pdf")
                    if (file != null) {
                        shareFile(context, file, "application/pdf")
                    } else {
                        Toast.makeText(context, "Failed to build PDF", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = PineGreen)
            ) {
                Text("Export PDF Summary", color = Color.White)
            }

            Button(
                onClick = {
                    val csvBytes = Exporter.generateExcelCsvData(periodEntries, currency)
                    val cacheFile = File(context.cacheDir, "Period_Report.csv")
                    try {
                        FileOutputStream(cacheFile).use { it.write(csvBytes) }
                        shareFile(context, cacheFile, "text/csv")
                    } catch (e: Exception) {
                        Toast.makeText(context, "Failed to write CSV", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
            ) {
                Text("Export CSV", color = Color.White)
            }
        }

        // List of entries in range preview
        Text(text = "Entries In This Period (${periodEntries.size})", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (periodEntries.isEmpty()) {
                    Text(
                        text = "No recorded shifts inside selection.",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    )
                } else {
                    periodEntries.forEach { item ->
                        var itemMinutes = 0
                        for (sh in item.shifts) {
                            val sm = DateTimeUtils.parseTimeToMinutes(sh.startTime)
                            val em = DateTimeUtils.parseTimeToMinutes(sh.endTime)
                            itemMinutes += DateTimeUtils.calculateDurationMinutes(sm, em)
                        }
                        val itemDec = DateTimeUtils.calculateDecimalHours(itemMinutes, settings.roundingMethod)
                        val itemGross = itemDec * item.entry.hourlyRate + item.miscellaneous.sumOf { it.amount }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = DateTimeUtils.formatDisplayDate(item.entry.date),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${item.entry.dayOfWeek} • ${DateTimeUtils.formatMinutesToHrsMins(itemMinutes)} (${DateTimeUtils.formatDecimalHoursDisplay(itemDec)})",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            Text(
                                text = DateTimeUtils.formatMoney(itemGross, currency),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = PineGreen
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, color = Color.Gray)
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
