package com.example

import android.app.Application
import com.example.di.AppContainer

class VibeUpApp : Application() {
    
    // Global container for manual dependency injection across ViewModels
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
