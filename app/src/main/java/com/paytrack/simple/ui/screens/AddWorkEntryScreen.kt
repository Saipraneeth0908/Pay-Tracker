package com.paytrack.simple.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
import com.paytrack.simple.data.entity.MiscellaneousEntity
import com.paytrack.simple.data.entity.ShiftEntity
import com.paytrack.simple.ui.theme.PineGreen
import com.paytrack.simple.ui.theme.RoyalBlue
import com.paytrack.simple.util.DateTimeUtils
import com.paytrack.simple.ui.viewmodel.PayTrackViewModel
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.foundation.BorderStroke

@Composable
fun AddWorkEntryScreen(viewModel: PayTrackViewModel, onSaved: () -> Unit) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val editingEntry by viewModel.editingWorkEntry.collectAsState()

    // 1. Core Fields
    var selectedDate by remember { mutableStateOf(DateTimeUtils.getCurrentDateStr()) }
    var isAlone by remember { mutableStateOf(false) }
    var hourlyRate by remember { mutableStateOf(11.0) }
    var notes by remember { mutableStateOf("") }

    // 2. Shifts
    var shiftsList = remember { mutableStateListOf<ShiftEntity>() }

    // 3. Miscellaneous
    var miscDescription by remember { mutableStateOf("") }
    var miscAmountStr by remember { mutableStateOf("") }

    // On pre-populate / editing
    LaunchedEffect(editingEntry) {
        if (editingEntry != null) {
            val details = editingEntry!!
            selectedDate = details.entry.date
            isAlone = details.entry.isAlone
            hourlyRate = details.entry.hourlyRate
            notes = details.entry.notes

            shiftsList.clear()
            shiftsList.addAll(details.shifts)

            val firstMisc = details.miscellaneous.firstOrNull()
            if (firstMisc != null) {
                miscDescription = firstMisc.description
                miscAmountStr = if (firstMisc.amount > 0) firstMisc.amount.toString() else ""
            } else {
                miscDescription = ""
                miscAmountStr = ""
            }
        } else {
            selectedDate = DateTimeUtils.getCurrentDateStr()
            isAlone = false
            hourlyRate = settings.normalHourlyRate
            notes = ""
            shiftsList.clear()
            shiftsList.add(ShiftEntity(startTime = "09:00", endTime = "17:00"))
            miscDescription = ""
            miscAmountStr = ""
        }
    }

    // Dynamic rates sync when "isAlone" changes, unless edited manually
    var rateAutoSynced by remember { mutableStateOf(true) }
    LaunchedEffect(isAlone, settings) {
        if (rateAutoSynced && editingEntry == null) {
            hourlyRate = if (isAlone) settings.aloneHourlyRate else settings.normalHourlyRate
        }
    }

    val dayOfWeekName = DateTimeUtils.getDayOfWeek(selectedDate)

    // Calculate real-time totals
    var totalMinutes = 0
    val shiftDetailsList = shiftsList.map { shift ->
        val startMin = DateTimeUtils.parseTimeToMinutes(shift.startTime)
        val endMin = DateTimeUtils.parseTimeToMinutes(shift.endTime)
        val duration = DateTimeUtils.calculateDurationMinutes(startMin, endMin)
        totalMinutes += duration
        Pair(shift, duration)
    }

    val decimalHours = DateTimeUtils.calculateDecimalHours(totalMinutes, settings.roundingMethod)
    val basePay = decimalHours * hourlyRate
    val parsedMiscAmount = miscAmountStr.toDoubleOrNull() ?: 0.0
    val dailyGrandTotal = basePay + parsedMiscAmount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = if (editingEntry != null) "Edit Work Entry" else "Add Work Entry",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1A1C1E)
        )

        // Date selection row
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "DATE & DAY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            val calendar = Calendar.getInstance()
                            if (selectedDate.isNotEmpty()) {
                                try {
                                    val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDate)
                                    if (parsed != null) calendar.time = parsed
                                } catch (e: Exception) {}
                            }
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    val rawMonth = String.format(Locale.US, "%02d", month + 1)
                                    val rawDay = String.format(Locale.US, "%02d", dayOfMonth)
                                    selectedDate = "$year-$rawMonth-$rawDay"
                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                    ) {
                        Text(text = "Select Date")
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = DateTimeUtils.formatDisplayDate(selectedDate),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = dayOfWeekName, fontSize = 13.sp, color = RoyalBlue, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Shift times management card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "SHIFTS WORKED", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    
                    // Add shift button
                    TextButton(
                        onClick = {
                            shiftsList.add(ShiftEntity(startTime = "09:00", endTime = "17:00"))
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Add Split Shift")
                    }
                }

                if (shiftsList.isEmpty()) {
                    Text(
                        text = "No shifts configured. Tap '+' to add a shift.",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    )
                }

                shiftsList.forEachIndexed { index, shift ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.LightGray.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Shift #${index + 1}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = RoyalBlue
                            )
                            
                            // Delete button (keep at least one shift)
                            if (shiftsList.size > 1) {
                                IconButton(
                                    onClick = { shiftsList.removeAt(index) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Start Time Button
                            Button(
                                onClick = {
                                    val parts = shift.startTime.split(":")
                                    val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
                                    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                    TimePickerDialog(context, { _, hour, minute ->
                                        val hh = String.format(Locale.US, "%02d", hour)
                                        val mm = String.format(Locale.US, "%02d", minute)
                                        shiftsList[index] = shift.copy(startTime = "$hh:$mm")
                                    }, h, m, false).show()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSurface)
                            ) {
                                Text(text = "Start: " + formatDisplayTimeStr(shift.startTime))
                            }

                            // End Time Button
                            Button(
                                onClick = {
                                    val parts = shift.endTime.split(":")
                                    val h = parts.getOrNull(0)?.toIntOrNull() ?: 17
                                    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                    TimePickerDialog(context, { _, hour, minute ->
                                        val hh = String.format(Locale.US, "%02d", hour)
                                        val mm = String.format(Locale.US, "%02d", minute)
                                        shiftsList[index] = shift.copy(endTime = "$hh:$mm")
                                    }, h, m, false).show()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSurface)
                            ) {
                                Text(text = "End: " + formatDisplayTimeStr(shift.endTime))
                            }
                        }

                        val durationMinutes = DateTimeUtils.calculateDurationMinutes(
                            DateTimeUtils.parseTimeToMinutes(shift.startTime),
                            DateTimeUtils.parseTimeToMinutes(shift.endTime)
                        )
                        Text(
                            text = "Shift Duration: ${DateTimeUtils.formatMinutesToHrsMins(durationMinutes)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Gray,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Rate and toggle card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "HOURLY RATES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Alone Shift Payrate?", fontSize = 14.sp)
                        Text(text = "Check to apply alone rate (~" + settings.defaultCurrencySymbol + settings.aloneHourlyRate + ")", fontSize = 11.sp, color = Color.Gray)
                    }
                    Switch(
                        checked = isAlone,
                        onCheckedChange = {
                            isAlone = it
                            rateAutoSynced = true
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Manual Rate: " + settings.defaultCurrencySymbol, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    OutlinedTextField(
                        value = hourlyRate.toString(),
                        onValueChange = {
                            rateAutoSynced = false
                            val d = it.toDoubleOrNull()
                            if (d != null) hourlyRate = d
                        },
                        modifier = Modifier.width(100.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors()
                    )
                }
            }
        }

        // Miscellaneous card (ice, coconut, bagels, etc.)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "MISCELLANEOUS (BAGELS, ICE, ETC.)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                
                OutlinedTextField(
                    value = miscDescription,
                    onValueChange = { miscDescription = it },
                    label = { Text("Misc Description (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = miscAmountStr,
                    onValueChange = { miscAmountStr = it },
                    label = { Text("Misc Amount (${settings.defaultCurrencySymbol})") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }

        // Notes and extra card
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Day Notes / General Context") },
            modifier = Modifier.fillMaxWidth().height(100.dp),
            maxLines = 4
        )

        // Real-Time Preview calculations Block
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.6f)),
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.75f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "DAILY CALCULATIONS REAL-TIME PREVIEW", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1C1E))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "Total Hours Worked:", fontSize = 13.sp)
                    Text(
                        text = "${DateTimeUtils.formatMinutesToHrsMins(totalMinutes)} (${DateTimeUtils.formatDecimalHoursDisplay(decimalHours)} decimal)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "Salary Pay (${settings.defaultCurrencySymbol}${String.format(Locale.US, "%.1f", hourlyRate)}/hr):", fontSize = 13.sp)
                    Text(
                        text = DateTimeUtils.formatMoney(basePay, settings.defaultCurrencySymbol),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "Miscellaneous total:", fontSize = 13.sp)
                    Text(
                        text = DateTimeUtils.formatMoney(parsedMiscAmount, settings.defaultCurrencySymbol),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Divider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 1.dp)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "DAILY NET TOTAL DUE:", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = DateTimeUtils.formatMoney(dailyGrandTotal, settings.defaultCurrencySymbol),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = PineGreen
                    )
                }
            }
        }

        // Save entry button
        Button(
            onClick = {
                // Add default shift if empty
                val finalShifts = if (shiftsList.isEmpty()) {
                    listOf(ShiftEntity(startTime = "09:00", endTime = "17:00"))
                } else shiftsList.toList()

                val finalMisc = if (miscDescription.isNotEmpty() || parsedMiscAmount > 0) {
                    listOf(MiscellaneousEntity(description = miscDescription, amount = parsedMiscAmount, workEntryId = 0L))
                } else emptyList()

                viewModel.saveWorkEntry(
                    date = selectedDate,
                    dayOfWeek = dayOfWeekName,
                    isAlone = isAlone,
                    hourlyRate = hourlyRate,
                    notes = notes,
                    shifts = finalShifts,
                    miscellaneous = finalMisc
                )
                onSaved()
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PineGreen)
        ) {
            Text(text = "Save Work Entry", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(modifier = Modifier.height(24.dp))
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
