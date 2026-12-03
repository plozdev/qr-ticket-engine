package com.ticketapp.ui.navigation

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ticketapp.ui.attendee.AttendeeTicketViewModel
import com.ticketapp.ui.scanner.GateScannerViewModel
import com.ticketapp.ui.screen.AttendeeQrScreen
import com.ticketapp.ui.screen.GateScannerScreen
import com.ticketapp.ui.theme.DarkBorder
import com.ticketapp.ui.theme.DarkSurface
import com.ticketapp.ui.theme.BrandLight
import com.ticketapp.ui.theme.BrandPrimary

@Composable
fun MainAppNavigation(
    attendeeViewModel: AttendeeTicketViewModel,
    scannerViewModel: GateScannerViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val items = listOf(
        Screen.Attendee,
        Screen.Scanner
    )

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = DarkSurface,
                modifier = Modifier.border(width = 0.5.dp, color = DarkBorder)
            ) {
                items.forEach { screen ->
                    val isSelected = currentRoute == screen.route
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Text(
                                text = if (screen == Screen.Attendee) "🎟️" else "📷",
                                fontSize = 18.sp
                            )
                        },
                        label = {
                            Text(
                                text = screen.title,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) BrandLight else Color.Gray
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = BrandPrimary.copy(alpha = 0.25f),
                            selectedIconColor = BrandLight,
                            selectedTextColor = BrandLight,
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Attendee.route,
            modifier = modifier.padding(innerPadding)
        ) {
            composable(Screen.Attendee.route) {
                AttendeeQrScreen(
                    viewModel = attendeeViewModel,
                    onRefreshAll = {
                        attendeeViewModel.loadUserTickets()
                        scannerViewModel.loadActiveGates(silent = true)
                    }
                )
            }
            composable(Screen.Scanner.route) {
                GateScannerScreen(
                    viewModel = scannerViewModel
                )
            }
        }
    }
}

