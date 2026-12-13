package com.roadwatch.nativeapp.ui.theme

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf

class ThemeManager(context: Context) {
    private val prefs = context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
    private val _isDark = mutableStateOf(prefs.getBoolean("is_dark", false))
    val isDark: State<Boolean> = _isDark

    fun toggleTheme() {
        _isDark.value = !_isDark.value
        prefs.edit().putBoolean("is_dark", _isDark.value).apply()
    }
}

val LocalThemeManager = staticCompositionLocalOf<ThemeManager> { 
    error("No ThemeManager provided") 
}
