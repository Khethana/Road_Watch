package com.roadwatch.nativeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.roadwatch.nativeapp.ui.navigation.AppNavGraph
import com.roadwatch.nativeapp.ui.theme.LocalThemeManager
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme
import com.roadwatch.nativeapp.ui.theme.ThemeManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val themeManager = remember { ThemeManager(applicationContext) }

            CompositionLocalProvider(LocalThemeManager provides themeManager) {
                RoadWatchTheme(isDark = themeManager.isDark.value) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = RoadWatchTheme.colors.page
                    ) {
                        AppNavGraph()
                    }
                }
            }
        }
    }
}
