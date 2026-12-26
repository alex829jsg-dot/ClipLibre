package com.cliplibre.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.cliplibre.app.data.HistoryStore
import com.cliplibre.app.data.SettingsStore
import com.cliplibre.app.data.UpdateChecker
import com.cliplibre.app.data.YtDlpEngine

class ClipLibreApp : Application() {
    lateinit var engine: YtDlpEngine
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var history: HistoryStore
        private set
    lateinit var updateChecker: UpdateChecker
        private set

    override fun onCreate() {
        super.onCreate()
        engine = YtDlpEngine(this)
        settings = SettingsStore(this)
        history = HistoryStore(this)
        updateChecker = UpdateChecker()
        createDownloadChannel()
    }

    private fun createDownloadChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_DOWNLOADS,
                "Descargas de ClipLibre",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Progreso en tiempo real de tus descargas de video y audio."
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_DOWNLOADS = "cliplibre_downloads"
    }
}
