package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val TractoDarkColorScheme = darkColorScheme(
    primary = DieselAmber,
    onPrimary = Color(0xFF1A1100),
    primaryContainer = DieselAmberDark,
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = HighwayGreen,
    onSecondary = Color(0xFF001F14),
    secondaryContainer = HighwayGreenDark,
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = SkyCyan,
    onTertiary = Color(0xFF001D29),
    background = AsphaltDark,
    onBackground = ChromeSilver,
    surface = CabSlate,
    onSurface = ChromeSilver,
    surfaceVariant = CabPanel,
    onSurfaceVariant = SteelMuted,
    outline = CabBorder,
    error = AirAlertRed,
    onError = Color.White,
    errorContainer = AirAlertDark,
    onErrorContainer = Color(0xFFFEE2E2)
)

private val TractoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun TractoMexicoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TractoDarkColorScheme,
        typography = TractoTypography,
        shapes = TractoShapes,
        content = content
    )
}
