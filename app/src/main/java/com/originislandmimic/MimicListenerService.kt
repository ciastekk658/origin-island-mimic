package com.originislandmimic

import android.content.ComponentName
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService

/**
 * Podsłuchuje sesje multimedialne innych aplikacji (Spotify, YT Music, ...)
 * i odbija je jako własną sesję pod package name z whitelisty Origin Island.
 */
class MimicListenerService : NotificationListenerService() {

    companion object {
        @Volatile var instance: MimicListenerService? = null
    }

    private val main = Handler(Looper.getMainLooper())
    private var mgr: MediaSessionManager? = null
    private var source: MediaController? = null
    private var all: List<MediaController> = emptyList()
    private var watched: List<MediaController> = emptyList()
    private var registered = false

    private val pickRun = Runnable { pick() }
    private fun schedule() {
        main.removeCallbacks(pickRun)
        main.postDelayed(pickRun, 80)
    }

    private val ctrlCb = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) { schedule() }
        override fun onPlaybackStateChanged(state: PlaybackState?) { schedule() }
        override fun onSessionDestroyed() { schedule() }
    }

    private val sessionsCb = MediaSessionManager.OnActiveSessionsChangedListener { reload() }

    private val controls = object : IslandPublisher.Controls {
        override fun play() { source?.transportControls?.play() }
        override fun pause() { source?.transportControls?.pause() }
        override fun next() { source?.transportControls?.skipToNext() }
        override fun prev() { source?.transportControls?.skipToPrevious() }
        override fun seek(pos: Long) { source?.transportControls?.seekTo(pos) }
        override fun stop() { source?.transportControls?.stop() }
    }

    override fun onListenerConnected() {
        instance = this
        MimicState.connected.value = true
        IslandPublisher.controls = controls
        val m = getSystemService(MediaSessionManager::class.java)
        mgr = m
        try {
            m.addOnActiveSessionsChangedListener(sessionsCb, component(), main)
            registered = true
        } catch (_: SecurityException) {
        }
        reload()
    }

    override fun onListenerDisconnected() {
        shutdown()
    }

    override fun onDestroy() {
        shutdown()
        super.onDestroy()
    }

    private fun shutdown() {
        main.removeCallbacksAndMessages(null)
        unwatch()
        if (registered) {
            try { mgr?.removeOnActiveSessionsChangedListener(sessionsCb) } catch (_: Exception) {}
            registered = false
        }
        if (instance === this) instance = null
        MimicState.connected.value = false
        MimicState.now.value = null
        IslandPublisher.controls = null
        IslandPublisher.clear(this)
    }

    private fun component() = ComponentName(this, MimicListenerService::class.java)

    fun onSettingsChanged() {
        main.post { reload() }
    }

    fun toggle() {
        val s = source ?: return
        if (s.playbackState?.state == PlaybackState.STATE_PLAYING) s.transportControls.pause()
        else s.transportControls.play()
    }

    private fun unwatch() {
        watched.forEach { try { it.unregisterCallback(ctrlCb) } catch (_: Exception) {} }
        watched = emptyList()
    }

    private fun reload() {
        unwatch()
        val list: List<MediaController> = try {
            mgr?.getActiveSessions(component()) ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }
        all = list.filter { it.packageName != packageName }
        all.forEach { it.registerCallback(ctrlCb, main) }
        watched = all
        pick()
    }

    private fun pick() {
        val prefs = Prefs(this)
        if (!prefs.enabled) {
            source = null
            clearAll()
            return
        }
        val cur = source?.let { s -> all.firstOrNull { it.sessionToken == s.sessionToken } }
        val playing = if (cur?.playbackState?.state == PlaybackState.STATE_PLAYING) cur
        else all.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        source = playing ?: cur ?: all.firstOrNull { it.metadata != null }
        refresh(prefs)
    }

    private fun clearAll() {
        MimicState.now.value = null
        IslandPublisher.clear(this)
    }

    private fun refresh(prefs: Prefs) {
        val s = source
        if (s == null) { clearAll(); return }
        val ps = s.playbackState
        val state = ps?.state ?: PlaybackState.STATE_NONE
        if (state == PlaybackState.STATE_NONE || state == PlaybackState.STATE_STOPPED) { clearAll(); return }
        val playing = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        if (!playing && !prefs.keepAfterPause) { clearAll(); return }

        val m = s.metadata
        val pl = prefs.lang == 0
        val title = m?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: (if (pl) "Nieznany utwór" else "Unknown track")
        val artist = m?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: m?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: m?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val album = m?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val art = scale(
            m?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: m?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: m?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        )
        val dur = m?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L

        IslandPublisher.publish(
            this,
            Track(
                title, artist, album, art, dur,
                if (state == PlaybackState.STATE_BUFFERING) PlaybackState.STATE_PLAYING else state,
                ps?.position ?: 0L,
                ps?.playbackSpeed ?: 1f,
                ps?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime()
            )
        )
        MimicState.now.value = NowPlaying(
            title, artist, art, label(s.packageName), state == PlaybackState.STATE_PLAYING
        )
    }

    private fun scale(b: Bitmap?): Bitmap? {
        if (b == null || b.isRecycled) return null
        val max = maxOf(b.width, b.height)
        if (max <= 512) return b
        val f = 512f / max
        return Bitmap.createScaledBitmap(b, (b.width * f).toInt(), (b.height * f).toInt(), true)
    }

    private fun label(pkg: String): String = try {
        packageManager.getApplicationInfo(pkg, 0).loadLabel(packageManager).toString()
    } catch (_: Exception) {
        pkg
    }
}
