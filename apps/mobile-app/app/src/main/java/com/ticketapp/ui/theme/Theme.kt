package com.ticketapp.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = MomoPrimary,
    onPrimary = Color.White,
    primaryContainer = MomoContainer,
    onPrimaryContainer = MomoLight,
    secondary = MomoSecondary,
    onSecondary = Color.White,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onBackground = Color(0xFFF1EFF7),
    onSurface = Color(0xFFF1EFF7),
    error = AlertRed,
    errorContainer = AlertContainer
)

private val LightColorScheme = lightColorScheme(
    primary = MomoPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD8E6),
    onPrimaryContainer = MomoDark,
    secondary = MomoLight,
    onSecondary = Color.White,
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant,
    onBackground = Color(0xFF1B1920),
    onSurface = Color(0xFF1B1920),
    error = AlertDark,
    errorContainer = Color(0xFFFFDAD6)
)

@Composable
fun TicketAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Use our brand MoMo palette consistently
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
