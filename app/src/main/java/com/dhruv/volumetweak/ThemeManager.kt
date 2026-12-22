package com.dhruv.volumetweak

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.os.Build
import com.google.android.material.color.DynamicColors

enum class AppTheme(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val primaryColorHex: String,
    val surfaceHex: String,
    val styleRes: Int,
    val isDynamic: Boolean = false
) {
    DYNAMIC(
        id = "dynamic",
        displayName = "Material You",
        subtitle = "Matches your wallpaper (Android 12+)",
        primaryColorHex = "#D0BCFF",
        surfaceHex = "#141218",
        styleRes = R.style.Theme_VolumeButtonTweak,
        isDynamic = true
    ),
    NOTHING_RED(
        id = "nothing_red",
        displayName = "Crimson",
        subtitle = "OLED black with signature red",
        primaryColorHex = "#D71921",
        surfaceHex = "#161619",
        styleRes = R.style.Theme_VolumeButtonTweak
    ),
    INDIGO(
        id = "indigo",
        displayName = "Indigo",
        subtitle = "Deep slate with crisp blue",
        primaryColorHex = "#8AB4F8",
        surfaceHex = "#171E2A",
        styleRes = R.style.Theme_VolumeButtonTweak_Indigo
    ),
    SAGE(
        id = "sage",
        displayName = "Sage",
        subtitle = "Charcoal green with calm sage",
        primaryColorHex = "#81C995",
        surfaceHex = "#151E18",
        styleRes = R.style.Theme_VolumeButtonTweak_Sage
    ),
    AMBER(
        id = "amber_glow",
        displayName = "Amber",
        subtitle = "Matte espresso with warm amber",
        primaryColorHex = "#FBB03B",
        surfaceHex = "#1C1813",
        styleRes = R.style.Theme_VolumeButtonTweak_Amber
    ),
    MONO(
        id = "monochrome",
        displayName = "Mono",
        subtitle = "Minimal graphite and white",
        primaryColorHex = "#F2F2F2",
        surfaceHex = "#181818",
        styleRes = R.style.Theme_VolumeButtonTweak_Mono
    );

    fun getPrimaryColor(): Int = Color.parseColor(primaryColorHex)
    fun getSurfaceColor(): Int = Color.parseColor(surfaceHex)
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

    fun applyToActivity(activity: Activity) {
        val theme = getCurrentTheme(activity)
        activity.setTheme(theme.styleRes)
        if (theme.isDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            DynamicColors.applyToActivityIfAvailable(activity)
        }
    }
}
