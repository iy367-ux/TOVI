package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.platform.ToviNotificationHelper

class ToviApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ToviNotificationHelper.createChannels(this)
    }
}
