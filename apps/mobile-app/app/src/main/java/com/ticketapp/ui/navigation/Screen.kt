package com.ticketapp.ui.navigation

sealed class Screen(val route: String, val title: String) {
    object Attendee : Screen("attendee_screen", "🎟️ Vé của tôi")
    object Scanner : Screen("scanner_screen", "📷 Máy quét cổng")
}
