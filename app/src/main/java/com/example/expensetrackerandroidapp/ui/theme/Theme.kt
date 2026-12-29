package com.example.expensetrackerandroidapp.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

object AppThemeManager {
    var isDarkMode by mutableStateOf(false)
        private set

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences("expensetrack_appearance", Context.MODE_PRIVATE)
        isDarkMode = prefs.getBoolean("dark_mode", false)
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        isDarkMode = enabled
        context.getSharedPreferences("expensetrack_appearance", Context.MODE_PRIVATE)
            .edit().putBoolean("dark_mode", enabled).apply()
    }
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B55D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E7FF),
    onPrimaryContainer = Color(0xFF211B62),
    secondary = Color(0xFF168C83),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9F3EF),
    onSecondaryContainer = Color(0xFF073D38),
    tertiary = Color(0xFFE58B45),
    onTertiary = Color.White,
    background = Color(0xFFF6F7FC),
    onBackground = Color(0xFF1B1B2A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1B2A),
    surfaceVariant = Color(0xFFECECF5),
    onSurfaceVariant = Color(0xFF55566A),
    outline = Color(0xFFD2D3E0),
    error = Color(0xFFB3263E),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC5BEFF),
    onPrimary = Color(0xFF29216F),
    primaryContainer = Color(0xFF403A83),
    onPrimaryContainer = Color(0xFFE9E6FF),
    secondary = Color(0xFF83DCD1),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF075048),
    onSecondaryContainer = Color(0xFFB8F1E9),
    tertiary = Color(0xFFFFB978),
    onTertiary = Color(0xFF4A2500),
    background = Color(0xFF12131B),
    onBackground = Color(0xFFF0EFF8),
    surface = Color(0xFF20212C),
    onSurface = Color(0xFFF0EFF8),
    surfaceVariant = Color(0xFF30313E),
    onSurfaceVariant = Color(0xFFD0CFDC),
    outline = Color(0xFF555666),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun ExpenseTrackerAndroidAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (AppThemeManager.isDarkMode) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
