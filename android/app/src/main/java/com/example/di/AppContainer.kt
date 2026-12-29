package com.example.di

import android.content.Context
import com.example.data.local.ToviDatabase
import com.example.data.local.ToviPreferences
import com.example.data.repository.ToviRepository
import com.example.platform.UsageStatsMonitor

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: ToviDatabase = ToviDatabase.getInstance(appContext)
    val preferences: ToviPreferences = ToviPreferences(appContext)
    val usageMonitor: UsageStatsMonitor = UsageStatsMonitor(appContext)
    val repository: ToviRepository = ToviRepository(
        dao = database.toviDao(),
        preferences = preferences,
        usageMonitor = usageMonitor
    )
}
