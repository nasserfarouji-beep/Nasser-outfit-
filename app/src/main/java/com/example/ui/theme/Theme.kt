package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class AppThemeMode(
    val id: String,
    val isDarkDefault: Boolean,
    val previewBg: Color,
    val previewSurface: Color,
    val previewPrimary: Color,
    val previewSecondary: Color,
    val previewText: Color
) {
    OBSIDIENNE(
        id = "obsidienne",
        isDarkDefault = true,
        previewBg = Color(0xFF0E0E11),
        previewSurface = Color(0xFF18181D),
        previewPrimary = Color(0xFFD4AF37),
        previewSecondary = Color(0xFFD4A5A5),
        previewText = Color(0xFFF5F5F7)
    ),
    PORCELAINE(
        id = "porcelaine",
        isDarkDefault = false,
        previewBg = Color(0xFFF6F7F9),
        previewSurface = Color(0xFFFFFFFF),
        previewPrimary = Color(0xFF23304F),
        previewSecondary = Color(0xFFA8505A),
        previewText = Color(0xFF14161B)
    ),
    MAJORELLE(
        id = "majorelle",
        isDarkDefault = true,
        previewBg = Color(0xFF111A4E),
        previewSurface = Color(0xFF1C2770),
        previewPrimary = Color(0xFFFFD23F),
        previewSecondary = Color(0xFF35B8A6),
        previewText = Color(0xFFF4F6FF)
    ),
    ZELLIGE(
        id = "zellige",
        isDarkDefault = false,
        previewBg = Color(0xFFF2F7F5),
        previewSurface = Color(0xFFFFFFFF),
        previewPrimary = Color(0xFF0C6B52),
        previewSecondary = Color(0xFF1F4E8C),
        previewText = Color(0xFF0F1D19)
    ),
    ROSE_DAMAS(
        id = "rose_damas",
        isDarkDefault = false,
        previewBg = Color(0xFFFFF4F6),
        previewSurface = Color(0xFFFFFFFF),
        previewPrimary = Color(0xFF9E2F55),
        previewSecondary = Color(0xFF5B3F6E),
        previewText = Color(0xFF2B141D)
    ),
    STREET(
        id = "street",
        isDarkDefault = true,
        previewBg = Color(0xFF101014),
        previewSurface = Color(0xFF1A1A21),
        previewPrimary = Color(0xFFB8F03C),
        previewSecondary = Color(0xFFFF5D3A),
        previewText = Color(0xFFFFFFFF)
    ),
    DYNAMIC(
        id = "dynamic",
        isDarkDefault = true,
        previewBg = Color(0xFF141820),
        previewSurface = Color(0xFF202633),
        previewPrimary = Color(0xFF8AB4F8),
        previewSecondary = Color(0xFFA8DAB5),
        previewText = Color(0xFFF1F3F4)
    ),
    SYSTEM(
        id = "system",
        isDarkDefault = true,
        previewBg = Color(0xFF18181D),
        previewSurface = Color(0xFFF6F7F9),
        previewPrimary = Color(0xFFD4AF37),
        previewSecondary = Color(0xFF23304F),
        previewText = Color(0xFFF5F5F7)
    );

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id == id } ?: OBSIDIENNE
    }
}

private val ObsidienneScheme = darkColorScheme(
    primary = Color(0xFFD4AF37),
    onPrimary = Color(0xFF0E0E11),
    primaryContainer = Color(0xFF332B14),
    onPrimaryContainer = Color(0xFFD4AF37),
    secondary = Color(0xFFD4A5A5),
    onSecondary = Color(0xFF0E0E11),
    secondaryContainer = Color(0xFF382729),
    onSecondaryContainer = Color(0xFFD4A5A5),
    tertiary = Color(0xFF7FA68F),
    onTertiary = Color(0xFF0E0E11),
    background = Color(0xFF0E0E11),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF18181D),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF202027),
    onSurfaceVariant = Color(0xFFADADB8),
    surfaceContainerLowest = Color(0xFF0E0E11),
    surfaceContainerLow = Color(0xFF121216),
    surfaceContainer = Color(0xFF18181D),
    surfaceContainerHigh = Color(0xFF202027),
    surfaceContainerHighest = Color(0xFF282831),
    outline = Color(0xFF2A2A32),
    outlineVariant = Color(0xFF2A2A32),
    error = Color(0xFFE07A7A),
    onError = Color(0xFF0E0E11),
    errorContainer = Color(0xFF3C2022),
    onErrorContainer = Color(0xFFF4B6B6)
)

private val PorcelaineScheme = lightColorScheme(
    primary = Color(0xFF23304F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4E9F4),
    onPrimaryContainer = Color(0xFF162038),
    secondary = Color(0xFFA8505A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF7E4E6),
    onSecondaryContainer = Color(0xFF6B2630),
    tertiary = Color(0xFF3E6E5E),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF14161B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14161B),
    surfaceVariant = Color(0xFFECEEF3),
    onSurfaceVariant = Color(0xFF4E5361),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FAFC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFECEEF3),
    surfaceContainerHighest = Color(0xFFE1E4EC),
    outline = Color(0xFFD5DAE3),
    outlineVariant = Color(0xFFE2E6EE),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF69120D)
)

private val MajorelleScheme = darkColorScheme(
    primary = Color(0xFFFFD23F),
    onPrimary = Color(0xFF111A4E),
    primaryContainer = Color(0xFF3B3510),
    onPrimaryContainer = Color(0xFFFFE580),
    secondary = Color(0xFF35B8A6),
    onSecondary = Color(0xFF0A2420),
    secondaryContainer = Color(0xFF113F3A),
    onSecondaryContainer = Color(0xFF7BE3D4),
    tertiary = Color(0xFFF48FB1),
    onTertiary = Color(0xFF111A4E),
    background = Color(0xFF111A4E),
    onBackground = Color(0xFFF4F6FF),
    surface = Color(0xFF1C2770),
    onSurface = Color(0xFFF4F6FF),
    surfaceVariant = Color(0xFF253288),
    onSurfaceVariant = Color(0xFFC5CEF2),
    surfaceContainerLowest = Color(0xFF0C143D),
    surfaceContainerLow = Color(0xFF151F5D),
    surfaceContainer = Color(0xFF1C2770),
    surfaceContainerHigh = Color(0xFF253288),
    surfaceContainerHighest = Color(0xFF2F3E9E),
    outline = Color(0xFF38479E),
    outlineVariant = Color(0xFF2C3A8A),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3B0906),
    errorContainer = Color(0xFF5A1D1B),
    onErrorContainer = Color(0xFFFFCCC7)
)

private val ZelligeScheme = lightColorScheme(
    primary = Color(0xFF0C6B52),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD2EFE6),
    onPrimaryContainer = Color(0xFF063D2E),
    secondary = Color(0xFF1F4E8C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE8F8),
    onSecondaryContainer = Color(0xFF102F59),
    tertiary = Color(0xFFC27A2C),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF2F7F5),
    onBackground = Color(0xFF0F1D19),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F1D19),
    surfaceVariant = Color(0xFFE3ECE8),
    onSurfaceVariant = Color(0xFF425851),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6FAF8),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE3ECE8),
    surfaceContainerHighest = Color(0xFFD6E3DE),
    outline = Color(0xFFCAD9D3),
    outlineVariant = Color(0xFFDCE6E2),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF69120D)
)

private val RoseDamasScheme = lightColorScheme(
    primary = Color(0xFF9E2F55),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFADCE6),
    onPrimaryContainer = Color(0xFF5E142D),
    secondary = Color(0xFF5B3F6E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDE4F4),
    onSecondaryContainer = Color(0xFF342042),
    tertiary = Color(0xFFB26A4A),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFF4F6),
    onBackground = Color(0xFF2B141D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF2B141D),
    surfaceVariant = Color(0xFFF5E5EA),
    onSurfaceVariant = Color(0xFF664652),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF9FA),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF5E5EA),
    surfaceContainerHighest = Color(0xFFECDAE0),
    outline = Color(0xFFE4CAD3),
    outlineVariant = Color(0xFFEFDCE3),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF69120D)
)

private val StreetScheme = darkColorScheme(
    primary = Color(0xFFB8F03C),
    onPrimary = Color(0xFF101014),
    primaryContainer = Color(0xFF2A3810),
    onPrimaryContainer = Color(0xFFD5FA7A),
    secondary = Color(0xFFFF5D3A),
    onSecondary = Color(0xFF101014),
    secondaryContainer = Color(0xFF471B12),
    onSecondaryContainer = Color(0xFFFFA591),
    tertiary = Color(0xFF58D5FF),
    onTertiary = Color(0xFF101014),
    background = Color(0xFF101014),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1A1A21),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF24242E),
    onSurfaceVariant = Color(0xFFB4B4C2),
    surfaceContainerLowest = Color(0xFF0A0A0D),
    surfaceContainerLow = Color(0xFF14141A),
    surfaceContainer = Color(0xFF1A1A21),
    surfaceContainerHigh = Color(0xFF24242E),
    surfaceContainerHighest = Color(0xFF2F2F3B),
    outline = Color(0xFF31313D),
    outlineVariant = Color(0xFF262630),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF101014),
    errorContainer = Color(0xFF421919),
    onErrorContainer = Color(0xFFFFB3B3)
)

private fun ColorScheme.withAmoledBlack(): ColorScheme = copy(
    background = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF050507),
    surface = Color(0xFF0C0C10),
    surfaceContainer = Color(0xFF0C0C10),
    surfaceContainerHigh = Color(0xFF14141A),
    surfaceContainerHighest = Color(0xFF1C1C24),
    surfaceVariant = Color(0xFF14141A)
)

fun resolveColorScheme(
    mode: AppThemeMode,
    amoledBlack: Boolean,
    systemIsDark: Boolean,
    dynamicScheme: ColorScheme?
): ColorScheme {
    val base = when (mode) {
        AppThemeMode.OBSIDIENNE -> ObsidienneScheme
        AppThemeMode.PORCELAINE -> PorcelaineScheme
        AppThemeMode.MAJORELLE -> MajorelleScheme
        AppThemeMode.ZELLIGE -> ZelligeScheme
        AppThemeMode.ROSE_DAMAS -> RoseDamasScheme
        AppThemeMode.STREET -> StreetScheme
        AppThemeMode.DYNAMIC -> dynamicScheme ?: if (systemIsDark) ObsidienneScheme else PorcelaineScheme
        AppThemeMode.SYSTEM -> if (systemIsDark) ObsidienneScheme else PorcelaineScheme
    }
    val effectiveDark = when (mode) {
        AppThemeMode.SYSTEM, AppThemeMode.DYNAMIC -> systemIsDark
        else -> mode.isDarkDefault
    }
    return if (amoledBlack && effectiveDark) base.withAmoledBlack() else base
}

val AtelierShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun isThemeCurrentlyDark(mode: AppThemeMode): Boolean {
    val systemDark = isSystemInDarkTheme()
    return when (mode) {
        AppThemeMode.SYSTEM, AppThemeMode.DYNAMIC -> systemDark
        else -> mode.isDarkDefault
    }
}

@Composable
fun AtelierTheme(
    themeMode: AppThemeMode = AppThemeMode.OBSIDIENNE,
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val dynamicScheme = if (
        themeMode == AppThemeMode.DYNAMIC &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }
    val scheme = resolveColorScheme(
        mode = themeMode,
        amoledBlack = amoledBlack,
        systemIsDark = systemDark,
        dynamicScheme = dynamicScheme
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = Typography,
        shapes = AtelierShapes,
        content = content
    )
}
