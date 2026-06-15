package com.paytrack.simple.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import java.util.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paytrack.simple.ui.theme.PineGreen
import com.paytrack.simple.ui.theme.AlertCrimson
import com.paytrack.simple.ui.theme.RoyalBlue
import com.paytrack.simple.ui.viewmodel.PayTrackViewModel

@Composable
fun DashboardScreen(viewModel: PayTrackViewModel) {
    val metrics by viewModel.dashboardMetrics.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val currency = settings.defaultCurrencySymbol

    // Frosted colors helper
    val glassBg = Color.White.copy(alpha = 0.45f)
    val glassBorder = Color.White.copy(alpha = 0.65f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome and Current App State
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Welcome back!",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1C1E)
                )
                Text(
                    text = "PayTrack Simple Daily Workspace",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }
        }

        // Remaining Due Card - styled with beautiful brand gradient from-[#ff5f6d] to-[#ffc371]
        val activeGradient = Brush.linearGradient(
            colors = listOf(Color(0xFFFF5F6D), Color(0xFFFFC371))
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(activeGradient)
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "REMAINING BALANCE DUE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = String.format(Locale.US, "%s%.2f", currency, metrics.remainingDue),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "from " + String.format(Locale.US, "%s%.2f", currency, metrics.grossPay + metrics.miscellaneousAmount),
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.90f)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Paid: " + String.format(Locale.US, "%s%.2f", currency, metrics.totalPaid),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Horizontal Row of Grid metrics: total hours, gross pay, expenses
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Total Hours Card (Frosted 1)
            Card(
                modifier = Modifier.weight(1.0f),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = glassBg),
                border = BorderStroke(1.dp, glassBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "TOTAL HOURS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f", metrics.totalHours),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF1A1C1E)
                    )
                    Text(text = "Hrs Decimal", fontSize = 11.sp, color = Color.Gray)
                }
            }

            // Gross Pay Card (Frosted 2)
            Card(
                modifier = Modifier.weight(1.0f),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = glassBg),
                border = BorderStroke(1.dp, glassBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "GROSS PAY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = String.format(Locale.US, "%s%.2f", currency, metrics.grossPay),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF005FB8)
                    )
                    Text(text = "Base salary", fontSize = 11.sp, color = Color.Gray)
                }
            }

            // Expenses Card (Frosted 3)
            Card(
                modifier = Modifier.weight(1.0f),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = glassBg),
                border = BorderStroke(1.dp, glassBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "EXPENSES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = String.format(Locale.US, "%s%.2f", currency, metrics.miscellaneousAmount),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF0F9D58)
                    )
                    Text(text = "Extra items", fontSize = 11.sp, color = Color.Gray)
                }
            }
        }

        // Shift Breakdown Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = glassBg),
            border = BorderStroke(1.dp, glassBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "SHIFT TYPES BREAKDOWN",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    letterSpacing = 1.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Normal Shift Hours", fontSize = 13.sp, color = Color.Gray)
                        Text(
                            text = String.format(Locale.US, "%.2f hrs", metrics.normalHours),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A1C1E)
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Alone Shift Hours", fontSize = 13.sp, color = Color.Gray)
                        Text(
                            text = String.format(Locale.US, "%.2f hrs", metrics.aloneHours),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7B1FA2)
                        )
                    }
                }
            }
        }

        // Active Pay Period Summary
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = glassBg),
            border = BorderStroke(1.dp, glassBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ACTIVE PAY PERIOD: ${metrics.payPeriodLabel}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    letterSpacing = 1.sp
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Hours Worked", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            text = String.format(Locale.US, "%.2f hrs", metrics.payPeriodHours),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A1C1E)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Estimated Income", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            text = String.format(Locale.US, "%s%.2f", currency, metrics.payPeriodTotal),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF005FB8)
                        )
                    }
                }
            }
        }

        // Calendar Week Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = glassBg),
            border = BorderStroke(1.dp, glassBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "THIS CALENDAR WEEK (MON - SUN)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    letterSpacing = 1.sp
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Hours Worked", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            text = String.format(Locale.US, "%.2f hrs", metrics.weekHours),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A1C1E)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Week Total Earnings", fontSize = 12.sp, color = Color.Gray)
                        Text(
                            text = String.format(Locale.US, "%s%.2f", currency, metrics.weekTotal),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E8E3E)
                        )
                    }
                }
            }
        }
    }
}
