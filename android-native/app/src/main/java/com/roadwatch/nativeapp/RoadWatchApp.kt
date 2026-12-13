package com.roadwatch.nativeapp

import android.app.Application
import com.roadwatch.nativeapp.ui.error.GlobalExceptionHandler
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class RoadWatchApp : Application() {
    override fun onCreate() {
        super.onCreate()
        
        // Initialize Global Error Boundary to prevent abrupt crashes
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(GlobalExceptionHandler(this, defaultHandler))
    }
}
