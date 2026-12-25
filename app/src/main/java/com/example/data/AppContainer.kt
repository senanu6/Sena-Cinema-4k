package com.example.data.local

import android.app.Application
import com.example.data.remote.XtreamApiClient
import com.example.data.repository.IptvRepository
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

class AppContainer(app: Application) {
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val database: SenaStreamDatabase = SenaStreamDatabase.getInstance(app)
    val settingsPreferences: SettingsPreferences = SettingsPreferences(app)
    val xtreamApiClient: XtreamApiClient = XtreamApiClient(okHttpClient)

    val iptvRepository: IptvRepository = IptvRepository(
        context = app,
        playlistDao = database.playlistDao(),
        channelDao = database.channelDao(),
        epgDao = database.epgDao(),
        vodDao = database.vodDao(),
        watchHistoryDao = database.watchHistoryDao(),
        reminderDao = database.reminderDao(),
        okHttpClient = okHttpClient,
        xtreamClient = xtreamApiClient,
    )
}
