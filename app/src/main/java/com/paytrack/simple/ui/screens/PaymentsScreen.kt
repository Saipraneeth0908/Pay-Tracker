package com.paytrack.simple.ui.screens

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.paytrack.simple.data.entity.PaymentEntity
import com.paytrack.simple.ui.theme.PineGreen
import com.paytrack.simple.ui.theme.AlertCrimson
import com.paytrack.simple.ui.theme.RoyalBlue
import com.paytrack.simple.util.DateTimeUtils
import com.paytrack.simple.ui.viewmodel.PayTrackViewModel
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.foundation.BorderStroke

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(viewModel: PayTrackViewModel) {
    val context = LocalContext.current
    val payments by viewModel.allPayments.collectAsState()
    val metrics by viewModel.dashboardMetrics.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val currency = settings.defaultCurrencySymbol

    // New payment form fields
    var paymentDate by remember { mutableStateOf(DateTimeUtils.getCurrentDateStr()) }
    var periodStart by remember { mutableStateOf(DateTimeUtils.getCurrentDateStr()) }
    var periodEnd by remember { mutableStateOf(DateTimeUtils.getCurrentDateStr()) }
    var amountPaidStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var expandedForm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Payments Received",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        // Balance Tracker Header Block
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(text = "DUE VS PAID BALANCE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Remaining Outstanding Due", fontSize = 13.sp, color = Color.Gray)
                        val dueColor = if (metrics.remainingDue > 0) AlertCrimson else PineGreen
                        Text(
                            text = String.format(Locale.US, "%s%.2f", currency, metrics.remainingDue),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = dueColor
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Total Paid", fontSize = 11.sp, color = Color.Gray)
                        Text(
                            text = String.format(Locale.US, "%s%.2f", currency, metrics.totalPaid),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = PineGreen
                        )
                    }
                }

                Divider(color = Color.LightGray.copy(alpha = 0.5f), thickness = 1.dp)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "Total Gross Salary Earned:", fontSize = 12.sp, color = Color.Gray)
                    Text(
                        text = String.format(Locale.US, "%s%.2f", currency, metrics.grossPay + metrics.miscellaneousAmount),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Quick add action button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Payment History", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = { expandedForm = !expandedForm },
                colors = ButtonDefaults.buttonColors(containerColor = if (expandedForm) AlertCrimson else RoyalBlue)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = if (expandedForm) "Close Form" else "Log Payment")
            }
        }

        // Form expandable layout
        if (expandedForm) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "REGISTER NEW PAYMENT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RoyalBlue)

                    // Payment date picker
                    DatePickerItem(label = "Date Received:", dateStr = paymentDate) { paymentDate = it }

                    // Period dates
                    DatePickerItem(label = "Period Start Limit:", dateStr = periodStart) { periodStart = it }
                    DatePickerItem(label = "Period End Limit:", dateStr = periodEnd) { periodEnd = it }

                    // Amount Received
                    OutlinedTextField(
                        value = amountPaidStr,
                        onValueChange = { amountPaidStr = it },
                        label = { Text("Amount Paid ($currency)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    // Notes
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Payment notes (check number, bank receipt, etc.)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    // Save Button
                    Button(
                        onClick = {
                            val amount = amountPaidStr.toDoubleOrNull()
                            if (amount == null || amount <= 0.0) {
                                Toast.makeText(context, "Please enter a valid amount", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            viewModel.addPayment(
                                paymentDate = paymentDate,
                                start = periodStart,
                                end = periodEnd,
                                amount = amount,
                                notes = notes
                            )

                            // Reset fields
                            amountPaidStr = ""
                            notes = ""
                            expandedForm = false
                            Toast.makeText(context, "Logged payment successfully!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PineGreen)
                    ) {
                        Text(text = "Confirm Receive Payment", color = Color.White)
                    }
                }
            }
        }

        // List of payments received
        if (payments.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No payments logged yet.\nUse the 'Log Payment' form to register salary receipts.",
                    textAlign = TextAlign.Center,
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(payments, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Received ${DateTimeUtils.formatDisplayDate(item.paymentDate)}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Period covered: ${item.payPeriodStartDate} to ${item.payPeriodEndDate}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                                if (item.notes.isNotEmpty()) {
                                    Text(
                                        text = item.notes,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = DateTimeUtils.formatMoney(item.amountPaid, currency),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PineGreen
                                )
                                IconButton(
                                    onClick = { viewModel.deletePayment(item) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DatePickerItem(label: String, dateStr: String, onSelect: (String) -> Unit) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                val calendar = Calendar.getInstance()
                if (dateStr.isNotEmpty()) {
                    try {
                        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr)
                        if (parsed != null) calendar.time = parsed
                    } catch (e: Exception) {
                    }
                }
                DatePickerDialog(
                    context,
                    { _, year, month, dayOfMonth ->
                        val rawMonth = String.format(Locale.US, "%02d", month + 1)
                        val rawDay = String.format(Locale.US, "%02d", dayOfMonth)
                        onSelect("$year-$rawMonth-$rawDay")
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(
            text = DateTimeUtils.formatDisplayDate(dateStr),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = RoyalBlue
        )
    }
}
