package com.notara.player.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class AppThemePreset(
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean,
    val previewBg: Color,
    val previewAccent: Color
) {
    TOKYO_MIDNIGHT(
        displayName = "Tokyo Midnight",
        subtitle = "Acoustic Obsidian & Liquid Amber",
        isDark = true,
        previewBg = Color(0xFF060608),
        previewAccent = Color(0xFFF5A64B)
    ),
    SEOUL_CREAM(
        displayName = "Seoul Cream",
        subtitle = "Kertas krem, matcha & terakota",
        isDark = false,
        previewBg = Color(0xFFFAF6F0),
        previewAccent = Color(0xFFC86D4B)
    ),
    MATCHA_MILK(
        displayName = "Matcha Milk",
        subtitle = "Hijau sage lembut & menenangkan",
        isDark = false,
        previewBg = Color(0xFFF3F7F2),
        previewAccent = Color(0xFF4F7A5B)
    ),
    SAKURA_DUSK(
        displayName = "Sakura Dusk",
        subtitle = "Obsidian hangat & aksen sakura",
        isDark = true,
        previewBg = Color(0xFF0E0A0D),
        previewAccent = Color(0xFFE896AC)
    ),
    PURE_OLED(
        displayName = "Pure OLED",
        subtitle = "Hitam pekat hemat baterai",
        isDark = true,
        previewBg = Color(0xFF000000),
        previewAccent = Color(0xFF38BDF8)
    ),
    DYNAMIC_COVER(
        displayName = "Dinamis Sampul",
        subtitle = "Mengikuti warna sampul lagu",
        isDark = true,
        previewBg = Color(0xFF0B0C12),
        previewAccent = Color(0xFFA78BFA)
    )
}

@Immutable
data class NotaraExtendedColors(
    val isDark: Boolean,
    val accentBright: Color,
    val accentDeep: Color,
    val roseAccent: Color,
    val emeraldStatus: Color,
    val glassSurface: Color,
    val glassInset: Color,
    val hairlineBorder: Color,
    val accentBorder: Color,
    val specularTop: Color
) {
    val primaryButtonBrush: Brush
        get() = Brush.horizontalGradient(listOf(accentBright, accentDeep))
}

val LocalNotaraColors = staticCompositionLocalOf {
    NotaraExtendedColors(
        isDark = true,
        accentBright = Color(0xFFFFD089),
        accentDeep = Color(0xFFF5A64B),
        roseAccent = Color(0xFFE896AC),
        emeraldStatus = Color(0xFF4ADE80),
        glassSurface = Color(0xFF121116),
        glassInset = Color(0xFF0A0A0E),
        hairlineBorder = Color(0x18FFFFFF),
        accentBorder = Color(0x55F5A64B),
        specularTop = Color(0x22FFFFFF)
    )
}

object NotaraMono {
    val labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
    val labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = "tnum"
    )
    val titleSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.3.sp,
        fontFeatureSettings = "tnum"
    )
    val eyebrow = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 1.1.sp,
        fontFeatureSettings = "tnum"
    )
}

private val NotaraTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.45).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.15).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

object ThemePreferences {
    private const val PREFS_NAME = "notara_theme_prefs"
    private const val KEY_THEME = "selected_theme"

    fun loadTheme(context: Context): AppThemePreset {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME, AppThemePreset.TOKYO_MIDNIGHT.name)
        return AppThemePreset.entries.firstOrNull { it.name == raw }
            ?: AppThemePreset.TOKYO_MIDNIGHT
    }

    fun saveTheme(context: Context, preset: AppThemePreset) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, preset.name)
            .apply()
    }
}

fun buildNotaraColorScheme(preset: AppThemePreset, dynamicSeed: Color): ColorScheme {
    return when (preset) {
        // Selaras penuh dengan website Notara: "Acoustic Obsidian & Liquid Amber"
        AppThemePreset.TOKYO_MIDNIGHT -> darkColorScheme(
            primary = Color(0xFFF5A64B),
            onPrimary = Color(0xFF140D06),
            primaryContainer = Color(0xFF2B1F13),
            onPrimaryContainer = Color(0xFFFFD089),
            secondary = Color(0xFFE896AC),
            onSecondary = Color(0xFF2A1218),
            secondaryContainer = Color(0xFF2A1D22),
            onSecondaryContainer = Color(0xFFF8DCE4),
            background = Color(0xFF060608),
            onBackground = Color(0xFFF7F4EF),
            surface = Color(0xFF0C0B0F),
            onSurface = Color(0xFFF7F4EF),
            surfaceVariant = Color(0xFF141318),
            onSurfaceVariant = Color(0xFFABA39B),
            outline = Color(0xFF2D2A33)
        )
        AppThemePreset.SEOUL_CREAM -> lightColorScheme(
            primary = Color(0xFFC86D4B),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFF5E3D6),
            onPrimaryContainer = Color(0xFF3E1E12),
            secondary = Color(0xFF5D8069),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE3ECE5),
            onSecondaryContainer = Color(0xFF1B3022),
            background = Color(0xFFFAF6F0),
            onBackground = Color(0xFF261F1A),
            surface = Color(0xFFFAF6F0),
            onSurface = Color(0xFF261F1A),
            surfaceVariant = Color(0xFFF1E9DF),
            onSurfaceVariant = Color(0xFF6F6256),
            outline = Color(0xFFD8CCBE)
        )
        AppThemePreset.MATCHA_MILK -> lightColorScheme(
            primary = Color(0xFF4F7A5B),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDCEADF),
            onPrimaryContainer = Color(0xFF172E1E),
            secondary = Color(0xFFC68B59),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF2E6D8),
            onSecondaryContainer = Color(0xFF36210E),
            background = Color(0xFFF4F7F2),
            onBackground = Color(0xFF1F2821),
            surface = Color(0xFFF4F7F2),
            onSurface = Color(0xFF1F2821),
            surfaceVariant = Color(0xFFE6EEE4),
            onSurfaceVariant = Color(0xFF556758),
            outline = Color(0xFFC5D5C3)
        )
        AppThemePreset.SAKURA_DUSK -> darkColorScheme(
            primary = Color(0xFFE896AC),
            onPrimary = Color(0xFF281018),
            primaryContainer = Color(0xFF361D26),
            onPrimaryContainer = Color(0xFFFFE2EA),
            secondary = Color(0xFFF5A64B),
            onSecondary = Color(0xFF261608),
            secondaryContainer = Color(0xFF2B201C),
            onSecondaryContainer = Color(0xFFFFE4C4),
            background = Color(0xFF0D090C),
            onBackground = Color(0xFFF9EFF2),
            surface = Color(0xFF130E12),
            onSurface = Color(0xFFF9EFF2),
            surfaceVariant = Color(0xFF1C141A),
            onSurfaceVariant = Color(0xFFBBA5B0),
            outline = Color(0xFF382933)
        )
        AppThemePreset.PURE_OLED -> darkColorScheme(
            primary = Color(0xFF38BDF8),
            onPrimary = Color(0xFF041C28),
            primaryContainer = Color(0xFF0F2534),
            onPrimaryContainer = Color(0xFFD6F1FF),
            secondary = Color(0xFFF5A64B),
            onSecondary = Color(0xFF241600),
            secondaryContainer = Color(0xFF1E1A12),
            onSecondaryContainer = Color(0xFFFFE7B8),
            background = Color(0xFF000000),
            onBackground = Color(0xFFF8FAFC),
            surface = Color(0xFF050608),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF101216),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF23272F)
        )
        AppThemePreset.DYNAMIC_COVER -> {
            val primary = lerp(dynamicSeed, Color.White, 0.28f)
            val bg = lerp(Color(0xFF08080B), dynamicSeed, 0.06f)
            val card = lerp(Color(0xFF141319), dynamicSeed, 0.11f)
            darkColorScheme(
                primary = primary,
                onPrimary = Color(0xFF111114),
                primaryContainer = lerp(Color(0xFF221F2A), dynamicSeed, 0.30f),
                onPrimaryContainer = Color(0xFFF5F3F8),
                secondary = Color(0xFFF5A64B),
                onSecondary = Color(0xFF140D06),
                background = bg,
                onBackground = Color(0xFFF6F4F9),
                surface = bg,
                onSurface = Color(0xFFF6F4F9),
                surfaceVariant = card,
                onSurfaceVariant = Color(0xFFB0A9B9),
                outline = Color(0xFF332E3C)
            )
        }
    }
}

fun buildExtendedColors(preset: AppThemePreset, scheme: ColorScheme): NotaraExtendedColors {
    val isDark = preset.isDark
    val bright = when (preset) {
        AppThemePreset.TOKYO_MIDNIGHT -> Color(0xFFFFD089)
        AppThemePreset.PURE_OLED -> Color(0xFF7DD3FC)
        AppThemePreset.SAKURA_DUSK -> Color(0xFFFFBFD0)
        else -> lerp(scheme.primary, Color.White, if (isDark) 0.26f else 0.12f)
    }
    val deep = when (preset) {
        AppThemePreset.TOKYO_MIDNIGHT -> Color(0xFFF5A64B)
        else -> scheme.primary
    }
    return NotaraExtendedColors(
        isDark = isDark,
        accentBright = bright,
        accentDeep = deep,
        roseAccent = Color(0xFFE896AC),
        emeraldStatus = Color(0xFF4ADE80),
        glassSurface = if (isDark) scheme.surfaceVariant.copy(alpha = 0.86f) else scheme.surfaceVariant.copy(alpha = 0.92f),
        glassInset = if (isDark) Color(0xCC09090D) else scheme.background.copy(alpha = 0.72f),
        hairlineBorder = if (isDark) Color.White.copy(alpha = 0.09f) else scheme.outline.copy(alpha = 0.55f),
        accentBorder = scheme.primary.copy(alpha = if (isDark) 0.36f else 0.42f),
        specularTop = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f)
    )
}

@Composable
fun NotaraTheme(
    preset: AppThemePreset = AppThemePreset.TOKYO_MIDNIGHT,
    dynamicSeed: Color = Color(0xFFF5A64B),
    content: @Composable () -> Unit
) {
    val colorScheme = buildNotaraColorScheme(preset, dynamicSeed)
    val extended = buildExtendedColors(preset, colorScheme)
    CompositionLocalProvider(LocalNotaraColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NotaraTypography,
            content = content
        )
    }
}
