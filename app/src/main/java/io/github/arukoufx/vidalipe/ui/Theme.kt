package io.github.arukoufx.vidalipe.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Todos los colores de la app. Naranja: acciones. Violeta: títulos, bordes y selección.
 * `PaletteTest` verifica que cada par de texto y fondo cumpla el contraste WCAG AA.
 */
object Palette {
    /** Violeta y naranja neón sobre fondo oscuro. Sin brillos ni parpadeos. */
    val neon = darkColorScheme(
        primary = Color(0xFFFF8A1F),
        onPrimary = Color(0xFF1C0E00),
        primaryContainer = Color(0xFF3A2160),
        onPrimaryContainer = Color(0xFFF7F0FF),
        secondary = Color(0xFFC58BFF),
        onSecondary = Color(0xFF1B0A33),
        background = Color(0xFF120A1F),
        onBackground = Color(0xFFF5EEFF),
        surface = Color(0xFF120A1F),
        onSurface = Color(0xFFF5EEFF),
        surfaceVariant = Color(0xFF211335),
        onSurfaceVariant = Color(0xFFD5C6E8),
        surfaceContainerHigh = Color(0xFF211335),
        outline = Color(0xFF9B6BD6),
        outlineVariant = Color(0xFF4A3270),
        error = Color(0xFFFFB4A8),
        onError = Color(0xFF3B0A04),
    )

    /** Fondo claro y tonos apagados, para quien prefiere menos intensidad. */
    val soft = lightColorScheme(
        primary = Color(0xFF9A4600),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE9DDF5),
        onPrimaryContainer = Color(0xFF2A1740),
        secondary = Color(0xFF633A8F),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFF8F6FA),
        onBackground = Color(0xFF211A29),
        surface = Color(0xFFF8F6FA),
        onSurface = Color(0xFF211A29),
        surfaceVariant = Color(0xFFFFFFFF),
        onSurfaceVariant = Color(0xFF51475C),
        surfaceContainerHigh = Color(0xFFFFFFFF),
        outline = Color(0xFF7D6C90),
        outlineVariant = Color(0xFFD6CCDF),
        error = Color(0xFF9C2415),
        onError = Color(0xFFFFFFFF),
    )

    /** Pares de texto y fondo que usa la app. */
    fun textPairs(c: ColorScheme) = listOf(
        c.onBackground to c.background,
        c.onSurfaceVariant to c.background,
        c.onSurface to c.surfaceVariant,
        c.onSurfaceVariant to c.surfaceVariant,
        c.onPrimary to c.primary,
        c.primary to c.background,
        c.primary to c.surfaceVariant,
        c.secondary to c.background,
        c.secondary to c.surfaceVariant,
        c.onPrimaryContainer to c.primaryContainer,
        c.error to c.background,
        c.error to c.surfaceVariant,
    )
}

// Tamaños más grandes que los habituales. Crecen con el ajuste de letra del teléfono.
private val typography = Typography(
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 21.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold),
    displaySmall = TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodySmall = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 15.sp, lineHeight = 20.sp),
)

private val shapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp),
)

@Composable
fun VidaTheme(softColors: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (softColors) Palette.soft else Palette.neon,
        typography = typography,
        shapes = shapes,
        content = content,
    )
}
