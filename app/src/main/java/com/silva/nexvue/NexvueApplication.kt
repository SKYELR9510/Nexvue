package com.silva.nexvue

import android.app.Application
import com.silva.nexvue.playback.SleepTimer
import com.silva.nexvue.data.DownloaderImpl
import com.silva.nexvue.data.AppUpdater
import com.silva.nexvue.data.AutoBackup
import com.silva.nexvue.data.ListeningStats
import com.silva.nexvue.data.MusicArtwork
import com.silva.nexvue.data.MusicCharts
import com.silva.nexvue.data.MusicLibrary
import com.silva.nexvue.data.OfflineDownloads
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import java.util.Locale

class NexvueApplication : Application() {
    val sleepTimer = SleepTimer()
    lateinit var library: MusicLibrary
        private set

    lateinit var offline: OfflineDownloads
        private set

    lateinit var backup: AutoBackup
        private set

    lateinit var updater: AppUpdater
        private set

    internal lateinit var stats: ListeningStats
        private set

    override fun onCreate() {
        super.onCreate()
        val locale = Locale.getDefault()
        val country = locale.country.ifBlank { "PE" }
        NewPipe.init(
            DownloaderImpl.init(),
            Localization(locale.language.ifBlank { "es" }, country),
            ContentCountry(country),
        )
        MusicArtwork.init(this)
        MusicCharts.init(this)
        NexvueTheme.init(this)
        stats = ListeningStats(this)
        library = MusicLibrary(this)
        backup = AutoBackup(this, library).also(AutoBackup::start)
        updater = AppUpdater(this)
        offline = OfflineDownloads(this)
    }
}
