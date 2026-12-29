package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ToviDatabase
import com.example.data.local.ToviPreferences
import com.example.data.model.InstalledAppInfo
import com.example.data.repository.ToviRepository
import com.example.platform.UsageStatsMonitor
import com.example.widgets.ToviWidgetPreferences
import com.example.widgets.WidgetInstanceConfig
import com.example.widgets.WidgetThemeChoice
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ToviAuditRegressionTest {

    @Test
    fun widgetPreferences_removeConfigResetsDeletedWidgetToDefaults() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val widgetId = 4242
        ToviWidgetPreferences.saveConfig(
            context,
            widgetId,
            WidgetInstanceConfig(themeChoice = WidgetThemeChoice.BOTANICAL_LIGHT, quickSessionMinutes = 40)
        )
        val saved = ToviWidgetPreferences.getConfig(context, widgetId)
        assertEquals(WidgetThemeChoice.BOTANICAL_LIGHT, saved.themeChoice)
        assertEquals(40, saved.quickSessionMinutes)

        ToviWidgetPreferences.removeConfig(context, widgetId)
        val afterDelete = ToviWidgetPreferences.getConfig(context, widgetId)
        assertEquals(WidgetThemeChoice.MATCH_APP, afterDelete.themeChoice)
        assertEquals(25, afterDelete.quickSessionMinutes)
    }

    @Test
    fun repositoryExport_producesValidJsonWithFullRecordsAndEscapedControlChars() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ToviDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val prefs = ToviPreferences(context)
            val repo = ToviRepository(db.toviDao(), prefs, UsageStatsMonitor(context))
            repo.addWalletApp(InstalledAppInfo("com.example.social", "Social \"App\""))
            repo.addJournalEntry(
                mood = "Calm\tFocused",
                intention = "Read\r\nQuietly\\Peacefully",
                distraction = "Ping\u0007",
                nextTime = "Step away"
            )
            val rawJson = repo.buildLocalExportJson()
            val parsed = JSONObject(rawJson)

            assertEquals("TOVI", parsed.getString("app"))
            assertEquals("local-only", parsed.getString("storage"))
            assertEquals(1, parsed.getJSONArray("walletApps").length())
            assertEquals(1, parsed.getJSONArray("journalEntries").length())
            val entry = parsed.getJSONArray("journalEntries").getJSONObject(0)
            assertEquals("Calm\tFocused", entry.getString("mood"))
            assertEquals("Read\r\nQuietly\\Peacefully", entry.getString("intention"))
            assertTrue(parsed.has("schedules"))
            assertTrue(parsed.has("routines"))
            assertTrue(parsed.has("routineItems"))
            assertTrue(parsed.has("goals"))
            assertTrue(parsed.has("purposefulSessions"))
            assertTrue(parsed.has("interruptionEvents"))
            assertTrue(parsed.has("returnCues"))
            assertTrue(parsed.has("healthyAlternatives"))
        } finally {
            db.close()
        }
    }
}
