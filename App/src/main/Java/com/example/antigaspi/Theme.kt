package com.example.antigaspi

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Brand = Color(0xFF2E7D32)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2E7D32), onPrimary = Color.White,
    primaryContainer = Color(0xFFD7EFD8), onPrimaryContainer = Color(0xFF0B3D0F),
    secondary = Color(0xFFEF8A17), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE8CC), onSecondaryContainer = Color(0xFF4A2A00),
    tertiary = Color(0xFF1E88E5),
    background = Color(0xFFF4F7F3), onBackground = Color(0xFF1B1C1A),
    surface = Color.White, onSurface = Color(0xFF1B1C1A),
    surfaceVariant = Color(0xFFE6EEE4), onSurfaceVariant = Color(0xFF5A655A),
    outline = Color(0xFFC3CCC0), error = Color(0xFFD32F2F), errorContainer = Color(0xFFFFDAD6)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF81C784), onPrimary = Color(0xFF003910),
    primaryContainer = Color(0xFF1F4D24), onPrimaryContainer = Color(0xFFD7EFD8),
    secondary = Color(0xFFFFB74D), onSecondary = Color(0xFF442B00),
    secondaryContainer = Color(0xFF5C3A00), onSecondaryContainer = Color(0xFFFFE8CC),
    tertiary = Color(0xFF64B5F6),
    background = Color(0xFF121412), onBackground = Color(0xFFE3E3DE),
    surface = Color(0xFF1C1F1B), onSurface = Color(0xFFE3E3DE),
    surfaceVariant = Color(0xFF2D332C), onSurfaceVariant = Color(0xFFB9C4B6),
    outline = Color(0xFF5A655A), error = Color(0xFFFFB4AB), errorContainer = Color(0xFF5C1A15)
)

@Composable
fun AppTheme(dark: Boolean, content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = if (dark) DarkColors else LightColors,
    shapes = Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(24.dp)),
    typography = Typography(
        headlineMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 28.sp),
        headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp),
        titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp),
        titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    ),
    content = content
)
