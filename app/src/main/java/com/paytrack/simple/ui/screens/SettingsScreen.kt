package com.paytrack.simple.ui.screens

import android.widget.Toast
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paytrack.simple.data.entity.SettingsEntity
import com.paytrack.simple.ui.theme.PineGreen
import com.paytrack.simple.ui.theme.RoyalBlue
import com.paytrack.simple.ui.viewmodel.PayTrackViewModel
import androidx.compose.foundation.BorderStroke

@Composable
fun SettingsScreen(viewModel: PayTrackViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()

    // Forms bind
    var normalRateStr by remember { mutableStateOf("") }
    var aloneRateStr by remember { mutableStateOf("") }
    var currencySymbol by remember { mutableStateOf("") }
    var roundingMethod by remember { mutableStateOf("") }
    var payPeriodType by remember { mutableStateOf("") }

    // Init values
    LaunchedEffect(settings) {
        normalRateStr = settings.normalHourlyRate.toString()
        aloneRateStr = settings.aloneHourlyRate.toString()
        currencySymbol = settings.defaultCurrencySymbol
        roundingMethod = settings.roundingMethod
        payPeriodType = settings.defaultPayPeriodType
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Settings Configuration",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        // General Rates Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "HOURLY SETTINGS RATES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)

                OutlinedTextField(
                    value = normalRateStr,
                    onValueChange = { normalRateStr = it },
                    label = { Text("Normal Shift Hourly Rate") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = aloneRateStr,
                    onValueChange = { aloneRateStr = it },
                    label = { Text("Alone Shift Hourly Rate") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = currencySymbol,
                    onValueChange = { currencySymbol = it },
                    label = { Text("Default Currency Symbol (e.g. $, £, €)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }

        // Calculations & Rounding Methods Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "ROUNDING ALGORITHMS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "Rounding Method", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RoyalBlue)
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = roundingMethod == "exact",
                            onClick = { roundingMethod = "exact" }
                        )
                        Text(text = "Exact minutes (No Rounding)", modifier = Modifier.clickable { roundingMethod = "exact" })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = roundingMethod == "2_decimals",
                            onClick = { roundingMethod = "2_decimals" }
                        )
                        Text(text = "Standard 2 decimal places", modifier = Modifier.clickable { roundingMethod = "2_decimals" })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = roundingMethod == "15_minutes",
                            onClick = { roundingMethod = "15_minutes" }
                        )
                        Text(text = "Nearest 15 minutes (Quarter hours)", modifier = Modifier.clickable { roundingMethod = "15_minutes" })
                    }
                }
            }
        }

        // Standard Pay Period Mode
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "STANDARD PAY PERIOD COVERAGE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "Default Pay Period Mode", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RoyalBlue)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = payPeriodType == "weekly", onClick = { payPeriodType = "weekly" })
                        Text(text = "Weekly (Monday - Sunday)", modifier = Modifier.clickable { payPeriodType = "weekly" })
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = payPeriodType == "biweekly", onClick = { payPeriodType = "biweekly" })
                        Text(text = "Biweekly (1st-15th & 16th-End)", modifier = Modifier.clickable { payPeriodType = "biweekly" })
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = payPeriodType == "custom", onClick = { payPeriodType = "custom" })
                        Text(text = "Custom Periods (Dynamic)", modifier = Modifier.clickable { payPeriodType = "custom" })
                    }
                }
            }
        }

        // Save Settings Actions Button
        Button(
            onClick = {
                val normalRate = normalRateStr.toDoubleOrNull()
                val aloneRate = aloneRateStr.toDoubleOrNull()

                if (normalRate == null || aloneRate == null || ordinaryRateInBounds(normalRate, aloneRate)) {
                    Toast.makeText(context, "Please enter valid numeric pay rates", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                val finalSettings = SettingsEntity(
                    id = 1,
                    normalHourlyRate = normalRate,
                    aloneHourlyRate = aloneRate,
                    defaultCurrencySymbol = currencySymbol.ifEmpty { "$" },
                    roundingMethod = roundingMethod,
                    defaultPayPeriodType = payPeriodType
                )

                viewModel.updateSettings(finalSettings)
                Toast.makeText(context, "Settings saved locally!", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PineGreen)
        ) {
            Text(text = "Save Settings Configuration", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

private fun ordinaryRateInBounds(normal: Double, alone: Double): Boolean {
    return normal <= 0.0 || alone <= 0.0
}
