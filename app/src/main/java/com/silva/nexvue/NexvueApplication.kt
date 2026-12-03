package com.silva.nexvue

import android.app.Application
import com.silva.nexvue.playback.SleepTimer
import com.silva.nexvue.data.DownloaderImpl
import com.silva.nexvue.data.MusicArtwork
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
        library = MusicLibrary(this)
        offline = OfflineDownloads(this)
    }
}
