package com.paytrack.simple

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.paytrack.simple.ui.screens.*
import com.paytrack.simple.ui.theme.PayTrackSimpleTheme
import com.paytrack.simple.ui.viewmodel.PayTrackViewModel
import com.paytrack.simple.ui.viewmodel.PayTrackViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: PayTrackViewModel by viewModels {
        PayTrackViewModelFactory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PayTrackSimpleTheme {
                AppMainShell(viewModel)
            }
        }
    }
}

data class NavigationTab(
    val route: String,
    val title: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppMainShell(viewModel: PayTrackViewModel) {
    var activeRoute by remember { mutableStateOf("home") }

    val bottomTabs = listOf(
        NavigationTab("home", "Home", Icons.Default.Home),
        NavigationTab("add_entry", "Add Entry", Icons.Default.Add),
        NavigationTab("entries", "Entries", Icons.Default.List),
        NavigationTab("payments", "Payments", Icons.Default.ThumbUp),
        NavigationTab("settings", "Settings", Icons.Default.Settings)
    )

    // Beautiful linear pastel gradient (simulating frosted glass background)
    val glassGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFFE0EAFC), // soft blue
            Color(0xFFFFF1EB), // soft orange
            Color(0xFFE0C3FC), // lavender
            Color(0xFFFDFCFB)  // warm white
        )
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(glassGradient),
        containerColor = Color.Transparent, // transparent scaffold shows the background gradient
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color(0xFF005FB8), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "PayTrack Simple",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A1C1E)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White.copy(alpha = 0.35f),
                    titleContentColor = Color(0xFF1A1C1E),
                    actionIconContentColor = Color(0xFF1A1C1E)
                ),
                actions = {
                    IconButton(onClick = { activeRoute = "smart_import" }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Raw Text Import")
                    }
                    IconButton(onClick = { activeRoute = "summary" }) {
                        Icon(Icons.Default.DateRange, contentDescription = "Custom Period Tracker")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White.copy(alpha = 0.4f),
                tonalElevation = 0.dp,
                modifier = Modifier.border(width = 0.5.dp, color = Color.White.copy(alpha = 0.5f))
            ) {
                bottomTabs.forEach { tab ->
                    NavigationBarItem(
                        selected = activeRoute == tab.route,
                        onClick = { activeRoute = tab.route },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontWeight = FontWeight.Medium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF005FB8),
                            selectedTextColor = Color(0xFF005FB8),
                            indicatorColor = Color.White.copy(alpha = 0.6f),
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glassGradient) // safeguard background on main view
                .padding(innerPadding)
        ) {
            when (activeRoute) {
                "home" -> DashboardScreen(viewModel)
                "add_entry" -> AddWorkEntryScreen(viewModel) {
                    activeRoute = "entries"
                }
                "entries" -> WorkEntryListScreen(viewModel) {
                    activeRoute = "add_entry"
                }
                "payments" -> PaymentsScreen(viewModel)
                "summary" -> PayPeriodSummaryScreen(viewModel)
                "smart_import" -> SmartImportScreen(viewModel) {
                    activeRoute = "entries"
                }
                "settings" -> SettingsScreen(viewModel)
                else -> DashboardScreen(viewModel)
            }
        }
    }
}
