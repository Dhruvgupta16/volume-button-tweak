package com.dhruv.volumetweak

import android.content.Context
import android.graphics.Color

enum class AppTheme(
    val id: String,
    val displayName: String,
    val primaryColorHex: String,
    val secondaryColorHex: String,
    val rootBgHex: String,
    val cardBgHex: String,
    val surfaceAltHex: String,
    val strokeColorHex: String,
    val consoleBgHex: String,
    val consoleTextHex: String,
    val textSecondaryHex: String,
    val subtitle: String,
    val darkTextOnPrimary: Boolean = false
) {
    NOTHING_RED(
        id = "nothing_red",
        displayName = "Crimson",
        primaryColorHex = "#D71921",
        secondaryColorHex = "#FF4D54",
        rootBgHex = "#000000",
        cardBgHex = "#0E0E0E",
        surfaceAltHex = "#181515",
        strokeColorHex = "#2A1819",
        consoleBgHex = "#060404",
        consoleTextHex = "#FF6B70",
        textSecondaryHex = "#8E8384",
        subtitle = "Nothing OS Signature OLED"
    ),
    CYBER_CYAN(
        id = "cyber_cyan",
        displayName = "Cyan",
        primaryColorHex = "#00E5FF",
        secondaryColorHex = "#76F2FF",
        rootBgHex = "#03090D",
        cardBgHex = "#09151C",
        surfaceAltHex = "#10222C",
        strokeColorHex = "#173847",
        consoleBgHex = "#02070A",
        consoleTextHex = "#4CEEFF",
        textSecondaryHex = "#7E9AA6",
        subtitle = "Abyssal High Contrast",
        darkTextOnPrimary = true
    ),
    NOTHING_MONOCHROME(
        id = "monochrome",
        displayName = "Mono",
        primaryColorHex = "#F5F5F5",
        secondaryColorHex = "#C8C8C8",
        rootBgHex = "#050505",
        cardBgHex = "#121212",
        surfaceAltHex = "#1D1D1D",
        strokeColorHex = "#2E2E2E",
        consoleBgHex = "#080808",
        consoleTextHex = "#E0E0E0",
        textSecondaryHex = "#8F8F8F",
        subtitle = "Editorial Pure Minimal",
        darkTextOnPrimary = true
    ),
    AMBER_GLOW(
        id = "amber_glow",
        displayName = "Amber",
        primaryColorHex = "#FF9F1C",
        secondaryColorHex = "#FFC15E",
        rootBgHex = "#090704",
        cardBgHex = "#15110B",
        surfaceAltHex = "#211A10",
        strokeColorHex = "#3A2B16",
        consoleBgHex = "#060503",
        consoleTextHex = "#FFB74D",
        textSecondaryHex = "#9E907C",
        subtitle = "Vintage Braun Warmth",
        darkTextOnPrimary = true
    ),
    MATRIX_GREEN(
        id = "matrix_green",
        displayName = "Matrix",
        primaryColorHex = "#00E676",
        secondaryColorHex = "#69F0AE",
        rootBgHex = "#030905",
        cardBgHex = "#0A150D",
        surfaceAltHex = "#122316",
        strokeColorHex = "#1B3B23",
        consoleBgHex = "#020703",
        consoleTextHex = "#38F28A",
        textSecondaryHex = "#7BA085",
        subtitle = "Phosphor Terminal",
        darkTextOnPrimary = true
    ),
    NEON_VIOLET(
        id = "neon_violet",
        displayName = "Violet",
        primaryColorHex = "#B388FF",
        secondaryColorHex = "#D4BAFF",
        rootBgHex = "#08050E",
        cardBgHex = "#130D1F",
        surfaceAltHex = "#1E1430",
        strokeColorHex = "#332052",
        consoleBgHex = "#06030A",
        consoleTextHex = "#C8A4FF",
        textSecondaryHex = "#9484AD",
        subtitle = "Tokyo Midnight Synth",
        darkTextOnPrimary = true
    ),
    SUNSET_CORAL(
        id = "sunset_coral",
        displayName = "Coral",
        primaryColorHex = "#FF6B4A",
        secondaryColorHex = "#FF9980",
        rootBgHex = "#0A0504",
        cardBgHex = "#170E0C",
        surfaceAltHex = "#241612",
        strokeColorHex = "#40221B",
        consoleBgHex = "#070403",
        consoleTextHex = "#FF8B70",
        textSecondaryHex = "#A38882",
        subtitle = "Solar Warm Espresso",
        darkTextOnPrimary = true
    ),
    NORDIC_FROST(
        id = "nordic_frost",
        displayName = "Frost",
        primaryColorHex = "#4FC3F7",
        secondaryColorHex = "#8AD8FA",
        rootBgHex = "#050A12",
        cardBgHex = "#0C1726",
        surfaceAltHex = "#142438",
        strokeColorHex = "#1E3A5C",
        consoleBgHex = "#03070D",
        consoleTextHex = "#78D1F8",
        textSecondaryHex = "#8098B0",
        subtitle = "Glacial Slate Blue",
        darkTextOnPrimary = true
    );

    fun getPrimaryColor(): Int = Color.parseColor(primaryColorHex)
    fun getSecondaryColor(): Int = Color.parseColor(secondaryColorHex)
    fun getRootBgColor(): Int = Color.parseColor(rootBgHex)
    fun getCardBgColor(): Int = Color.parseColor(cardBgHex)
    fun getSurfaceAltColor(): Int = Color.parseColor(surfaceAltHex)
    fun getStrokeColor(): Int = Color.parseColor(strokeColorHex)
    fun getConsoleBgColor(): Int = Color.parseColor(consoleBgHex)
    fun getConsoleTextColor(): Int = Color.parseColor(consoleTextHex)
    fun getTextSecondaryColor(): Int = Color.parseColor(textSecondaryHex)
    fun getOnPrimaryColor(): Int = if (darkTextOnPrimary) Color.parseColor("#0B0B0B") else Color.WHITE
}

object ThemeManager {
    private const val PREF_KEY_THEME = "app_theme"

    fun getCurrentTheme(context: Context): AppTheme {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        val savedId = prefs.getString(PREF_KEY_THEME, AppTheme.NOTHING_RED.id)
        return AppTheme.values().firstOrNull { it.id == savedId } ?: AppTheme.NOTHING_RED
    }

    fun setTheme(context: Context, theme: AppTheme) {
        val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        prefs.edit().putString(PREF_KEY_THEME, theme.id).apply()
    }
}
