package com.paytrack.simple.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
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
import com.paytrack.simple.data.entity.WorkEntryEntity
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkEntryListScreen(
    viewModel: PayTrackViewModel,
    onEditNavigate: () -> Unit
) {
    val context = LocalContext.current
    val entries by viewModel.filteredWorkEntries.collectAsState()
    val rawAllEntries by viewModel.allWorkEntries.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val currency = settings.defaultCurrencySymbol

    var query by remember { mutableStateOf("") }
    var selectedMonth by remember { mutableStateOf<String?>(null) } // null means "All"

    // Search trigger
    LaunchedEffect(query) {
        viewModel.setSearchQuery(query)
    }

    // Month filter trigger
    LaunchedEffect(selectedMonth) {
        viewModel.setMonthFilter(selectedMonth)
    }

    // Gather unique months for filter spinner
    val uniqueMonths = remember(rawAllEntries) {
        rawAllEntries.map { it.entry.date.substring(0, 7) }.distinct().sortedDescending()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Work Entries Log",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        // Search Bar
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search notes, shifts, description...") },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true
        )

        // Filters selector (Month quick filter and export buttons)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Month dropdown trigger
            var expandedDropdown by remember { mutableStateOf(false) }
            Box {
                Button(
                    onClick = { expandedDropdown = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSurface)
                ) {
                    Text(text = if (selectedMonth == null) "All Months" else selectedMonth!!)
                }
                DropdownMenu(
                    expanded = expandedDropdown,
                    onDismissRequest = { expandedDropdown = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("All Months") },
                        onClick = {
                            selectedMonth = null
                            expandedDropdown = false
                        }
                    )
                    uniqueMonths.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m) },
                            onClick = {
                                selectedMonth = m
                                expandedDropdown = false
                            }
                        )
                    }
                }
            }

            // EXPORT BUTTONS
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // PDF Button
                Button(
                    onClick = {
                        val file = Exporter.generatePdfDocument(context, entries, settings)
                        if (file != null) {
                            shareFile(context, file, "application/pdf")
                        } else {
                            Toast.makeText(context, "Failed to build PDF", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PineGreen)
                ) {
                    Text("PDF Report", fontSize = 11.sp)
                }

                // CSV Button
                Button(
                    onClick = {
                        val csvBytes = Exporter.generateExcelCsvData(entries, currency)
                        val cacheFile = File(context.cacheDir, "Earnings_Report.csv")
                        try {
                            FileOutputStream(cacheFile).use { it.write(csvBytes) }
                            shareFile(context, cacheFile, "text/csv")
                        } catch (e: Exception) {
                            Toast.makeText(context, "Failed to write CSV: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                ) {
                    Text("CSV", fontSize = 11.sp)
                }
            }
        }

        // List View
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No work entries matching the filters found.\nTap 'Add Entry' to register your hours.",
                    textAlign = TextAlign.Center,
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(entries, key = { it.entry.id }) { item ->
                    WorkEntryCard(
                        item = item,
                        currency = currency,
                        roundingMethod = settings.roundingMethod,
                        onEdit = {
                            viewModel.setEditingEntry(item)
                            onEditNavigate()
                        },
                        onDelete = {
                            viewModel.deleteWorkEntry(item.entry)
                            Toast.makeText(context, "Deleted Entry", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun WorkEntryCard(
    item: WorkEntryWithDetails,
    currency: String,
    roundingMethod: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    // Calculate details
    var totalMinutes = 0
    for (sh in item.shifts) {
        val sm = DateTimeUtils.parseTimeToMinutes(sh.startTime)
        val em = DateTimeUtils.parseTimeToMinutes(sh.endTime)
        totalMinutes += DateTimeUtils.calculateDurationMinutes(sm, em)
    }

    val decHrs = DateTimeUtils.calculateDecimalHours(totalMinutes, roundingMethod)
    val basePay = decHrs * item.entry.hourlyRate
    val miscAmount = item.miscellaneous.sumOf { it.amount }
    val dayTotal = basePay + miscAmount

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Row (Date, Day, badge, Pay)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = DateTimeUtils.formatDisplayDate(item.entry.date),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.entry.dayOfWeek,
                            fontSize = 13.sp,
                            color = RoyalBlue,
                            fontWeight = FontWeight.Medium
                        )
                        
                        // Alone badge
                        if (item.entry.isAlone) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = MysticPurple.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "ALONE SHIFT",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MysticPurple
                                )
                            }
                        }
                    }
                }

                // Balance Pay
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = DateTimeUtils.formatMoney(dayTotal, currency),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PineGreen
                    )
                    Text(
                        text = "${DateTimeUtils.formatMinutesToHrsMins(totalMinutes)} (${DateTimeUtils.formatDecimalHoursDisplay(decHrs)})",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }

            // Quick Info: shift times preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val timesSummary = item.shifts.joinToString(" + ") {
                    "${formatDisplayTimeStr(it.startTime)} - ${formatDisplayTimeStr(it.endTime)}"
                }
                Text(
                    text = timesSummary,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.weight(1f)
                )

                if (miscAmount > 0) {
                    Text(
                        text = "+ Misc: ${DateTimeUtils.formatMoney(miscAmount, currency)}",
                        fontSize = 12.sp,
                        color = MysticPurple,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Expandable details (Notes, Editing buttons, miscellaneous list)
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Divider(color = Color.LightGray.copy(alpha = 0.5f), thickness = 1.dp)

                    // Rates details
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Pay Rate Applied:", fontSize = 12.sp, color = Color.Gray)
                        Text(text = "$currency${item.entry.hourlyRate}/hr", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    // Miscellaneous list
                    if (item.miscellaneous.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(text = "Miscellaneous Items:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                            item.miscellaneous.forEach { m ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                    Text(text = "• ${m.description}", fontSize = 12.sp)
                                    Text(text = DateTimeUtils.formatMoney(m.amount, currency), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    // Notes
                    if (item.entry.notes.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(text = "Notes:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                            Text(
                                text = item.entry.notes,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Action buttons (Edit & Delete)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Edit Button
                        TextButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(widthValue = 4)
                            Text("Edit")
                        }

                        Spacer(widthValue = 12)

                        // Delete Button
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(contentColor = AlertCrimson)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(widthValue = 4)
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}

// Helpers for cleaner syntax
@Composable
private fun Spacer(widthValue: Int) {
    Spacer(modifier = Modifier.width(widthValue.dp))
}

/**
 * Triggers standard system share intent to share the generated file
 */
fun shareFile(context: Context, file: File, mimeType: String) {
    try {
        // Since we are running on modern Android sandboxes, let's share via general Intent.
        // To prevent FileUriExposedException on API 24+, standard platform builds can map standard file sharing.
        // If FileProvider is not natively initialized, standard cache or copying to public sharing or system intents works.
        // We can expose using standard Uri if allowed or copy content over!
        // To remain absolutely crash-safe on all devices, let's use standard Uri sharing or general fallback:
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PayTrack Summary"))
    } catch (e: Exception) {
        // Fallback standard copy to share/clipboard if FileProvider fails
        val textIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            val fileContent = file.readText()
            putExtra(Intent.EXTRA_TEXT, "PayTrack Simple Report Output:\n\n$fileContent")
        }
        context.startActivity(Intent.createChooser(textIntent, "Share Report Details (Fallback)"))
    }
}

private fun formatDisplayTimeStr(timeStr: String): String {
    val mins = DateTimeUtils.parseTimeToMinutes(timeStr)
    if (mins == -1) return timeStr
    var hours = mins / 60
    val m = mins % 60
    val amPm = if (hours >= 12) "PM" else "AM"
    if (hours > 12) hours -= 12
    else if (hours == 0) hours = 12
    return String.format(Locale.US, "%d:%02d %s", hours, m, amPm)
}
