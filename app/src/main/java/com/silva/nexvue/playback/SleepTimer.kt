package com.silva.nexvue.playback

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Owned by the playback service so it can pause audio while the activity is closed. */
class SleepTimer {
    private val handler = Handler(Looper.getMainLooper())
    private val current = MutableStateFlow<Long?>(null)
    val deadline = current.asStateFlow()
    private var pause: (() -> Unit)? = null
    private val expire = Runnable { finish() }

    fun attach(onExpire: () -> Unit) {
        pause = onExpire
    }

    fun start(minutes: Int) {
        if (pause == null || minutes <= 0) return
        val duration = minutes * 60_000L
        handler.removeCallbacks(expire)
        current.value = SystemClock.elapsedRealtime() + duration
        handler.postDelayed(expire, duration)
    }

    fun check() {
        val end = current.value ?: return
        if (SystemClock.elapsedRealtime() >= end) finish()
    }

    fun cancel() {
        handler.removeCallbacks(expire)
        current.value = null
    }

    fun detach() {
        cancel()
        pause = null
    }

    private fun finish() {
        cancel()
        pause?.invoke()
    }
}
