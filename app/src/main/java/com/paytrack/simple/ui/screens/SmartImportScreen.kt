package com.paytrack.simple.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.paytrack.simple.data.entity.ShiftEntity
import com.paytrack.simple.ui.theme.PineGreen
import com.paytrack.simple.ui.theme.RoyalBlue
import com.paytrack.simple.ui.theme.AlertCrimson
import com.paytrack.simple.ui.theme.GoldenRod
import com.paytrack.simple.ui.theme.MysticPurple
import com.paytrack.simple.util.DateTimeUtils
import com.paytrack.simple.util.ParsedWorkDay
import com.paytrack.simple.util.ParsedShift
import com.paytrack.simple.ui.viewmodel.PayTrackViewModel
import java.util.*
import androidx.compose.foundation.BorderStroke

@Composable
fun SmartImportScreen(
    viewModel: PayTrackViewModel,
    onImportCompleted: () -> Unit
) {
    val context = LocalContext.current
    val previews by viewModel.parsedImportPreviews.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val currency = settings.defaultCurrencySymbol

    var rawTextPaste by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    // Mutable list of previews for quick edits inside this screen
    var editablePreviews = remember { mutableStateListOf<ParsedWorkDay>() }

    LaunchedEffect(previews) {
        editablePreviews.clear()
        editablePreviews.addAll(previews)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Smart Notes Parser",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Paste your rough notebook notes here. The parser auto-detects dates, normal vs. alone hours, and complex split-shift durations.",
            fontSize = 13.sp,
            color = Color.Gray
        )

        // Raw Input area
        OutlinedTextField(
            value = rawTextPaste,
            onValueChange = { rawTextPaste = it },
            placeholder = {
                Text(
                    "Paste formats like:\n" +
                    "Thursday, 14th : 6:30 pm - 9:50 pm\n" +
                    "Friday, 15th : 9:00 am - 7:15 pm alone\n" +
                    "Saturday, 16th : 6 pm - 9pm\n" +
                    "8am - 6:30 pm + 8pm - 8:45 pm"
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            maxLines = 10
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    if (rawTextPaste.trim().isEmpty()) {
                        Toast.makeText(context, "Please paste some notes first", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    viewModel.parseRawTextImport(rawTextPaste)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
            ) {
                Text("Process Raw Notes")
            }

            if (editablePreviews.isNotEmpty()) {
                Button(
                    onClick = {
                        viewModel.clearImportPreviews()
                        rawTextPaste = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSurface)
                ) {
                    Text("Clear")
                }
            }
        }

        // Preview Section
        if (editablePreviews.isNotEmpty()) {
            Text(text = "Review Parse Results (${editablePreviews.size} items)", fontSize = 16.sp, fontWeight = FontWeight.Bold)

            // General Information
            val alertCount = editablePreviews.count { it.isUncertain }
            if (alertCount > 0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AlertCrimson.copy(alpha = 0.12f))
                ) {
                    Text(
                        text = "⚠ Found $alertCount rows requiring manual review. Please expand and correct the red fields before saving.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AlertCrimson,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Loop of previews
            editablePreviews.forEachIndexed { index, item ->
                val borderModifier = if (item.isUncertain) {
                    Modifier.border(1.5.dp, AlertCrimson, RoundedCornerShape(10.dp))
                } else Modifier

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(borderModifier),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (item.isUncertain) Color(0xFFFFF1F0).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.45f)
                    ),
                    border = BorderStroke(1.dp, if (item.isUncertain) Color.Red.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Line #${index + 1}: ${item.originalLine}",
                                    fontSize = 11.sp,
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = DateTimeUtils.formatDisplayDate(item.date),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.isUncertain) AlertCrimson else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.dayOfWeek,
                                        fontSize = 12.sp,
                                        color = RoyalBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (item.isAlone) {
                                        Box(
                                            modifier = Modifier
                                                .background(MysticPurple.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(text = "ALONE", fontSize = 9.sp, color = MysticPurple, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            // Show Quick totals if certain
                            if (!item.isUncertain) {
                                var totalMins = 0
                                for (s in item.shifts) {
                                    val sm = DateTimeUtils.parseTimeToMinutes(s.startTime)
                                    val em = DateTimeUtils.parseTimeToMinutes(s.endTime)
                                    totalMins += DateTimeUtils.calculateDurationMinutes(sm, em)
                                }
                                val decHrs = DateTimeUtils.calculateDecimalHours(totalMins, settings.roundingMethod)
                                val rate = if (item.isAlone) settings.aloneHourlyRate else settings.normalHourlyRate
                                Text(
                                    text = String.format(Locale.US, "%s%.2f", currency, decHrs * rate),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PineGreen
                                )
                            }
                        }

                        // Shifts Preview Breakdown
                        if (item.shifts.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item.shifts.forEach { s ->
                                    Box(
                                        modifier = Modifier
                                            .background(RoyalBlue.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(text = "${s.displayStartTime} - ${s.displayEndTime}", fontSize = 11.sp, color = RoyalBlue)
                                    }
                                }
                            }
                        }

                        // ERROR FIXING BLOCK
                        if (item.isUncertain) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White, RoundedCornerShape(6.dp))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Parser Warning: " + item.errorMessage,
                                    fontSize = 11.sp,
                                    color = AlertCrimson,
                                    fontWeight = FontWeight.Bold
                                )

                                // Fields to edit manually
                                OutlinedTextField(
                                    value = item.date,
                                    onValueChange = {
                                        editablePreviews[index] = item.copy(date = it)
                                    },
                                    label = { Text("Fix Date (yyyy-MM-dd)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = item.shifts.getOrNull(0)?.startTime ?: "09:00",
                                        onValueChange = {
                                            val oldShifts = item.shifts.toMutableList()
                                            if (oldShifts.isEmpty()) {
                                                oldShifts.add(ParsedShift(it, it, "17:00", "5:00 PM"))
                                            } else {
                                                oldShifts[0] = oldShifts[0].copy(startTime = it, displayStartTime = it)
                                            }
                                            editablePreviews[index] = item.copy(shifts = oldShifts)
                                        },
                                        label = { Text("Shift 1 Start (HH:MM)") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )

                                    OutlinedTextField(
                                        value = item.shifts.getOrNull(0)?.endTime ?: "17:00",
                                        onValueChange = {
                                            val oldShifts = item.shifts.toMutableList()
                                            if (oldShifts.isEmpty()) {
                                                oldShifts.add(ParsedShift("09:00", "9:00 AM", it, it))
                                            } else {
                                                oldShifts[0] = oldShifts[0].copy(endTime = it, displayEndTime = it)
                                            }
                                            editablePreviews[index] = item.copy(shifts = oldShifts)
                                        },
                                        label = { Text("Shift 1 End (HH:MM)") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = item.isAlone,
                                        onCheckedChange = {
                                            editablePreviews[index] = item.copy(isAlone = it)
                                        }
                                    )
                                    Text(text = "Is Alone Shift? (Applies higher rate)", fontSize = 12.sp)
                                }

                                Button(
                                    onClick = {
                                        // Try re-normalizing/validating manually edited fields
                                        val testDate = editablePreviews[index].date
                                        val testShifts = editablePreviews[index].shifts
                                        var isOk = true
                                        var errMsg = ""

                                        if (!testDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                                            isOk = false
                                            errMsg = "Invalid Date Format"
                                        }
                                        
                                        testShifts.forEach { s ->
                                            if (DateTimeUtils.parseTimeToMinutes(s.startTime) == -1 || DateTimeUtils.parseTimeToMinutes(s.endTime) == -1) {
                                                isOk = false
                                                errMsg = "Invalid Start/End Time String."
                                            }
                                        }

                                        if (isOk) {
                                            // Reconstruct as certain
                                            val updatedItem = editablePreviews[index].copy(
                                                isUncertain = false,
                                                dayOfWeek = DateTimeUtils.getDayOfWeek(testDate),
                                                errorMessage = ""
                                            )
                                            editablePreviews[index] = updatedItem
                                        } else {
                                            Toast.makeText(context, "Error: $errMsg", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PineGreen)
                                ) {
                                    Text("Re-Verify Fields")
                                }
                            }
                        }
                    }
                }
            }

            // CTA SAVE IMPORT ALL BUTTON
            Button(
                onClick = {
                    val containsUncertain = editablePreviews.any { it.isUncertain }
                    if (containsUncertain) {
                        Toast.makeText(context, "Please click 'Re-Verify Fields' to resolve red rows first", Toast.LENGTH_LONG).show()
                        return@Button
                    }

                    viewModel.saveImportedPreviews(editablePreviews.toList())
                    Toast.makeText(context, "Successfully saved all raw text entries to Room Database!", Toast.LENGTH_SHORT).show()
                    onImportCompleted()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PineGreen)
            ) {
                Text("Confirm Save All Approved Entries", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
