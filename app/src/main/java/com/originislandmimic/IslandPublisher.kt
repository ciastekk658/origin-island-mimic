package com.originislandmimic

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState

/**
 * Tworzy własną MediaSession + powiadomienie multimedialne.
 * Ponieważ applicationId = package name aplikacji z whitelisty vivo,
 * Origin Island traktuje to jak "prawdziwą" aplikację muzyczną.
 */
object IslandPublisher {
    const val CHANNEL = "mimic_island"
    const val NOTIF_ID = 4242
    const val A_PREV = "mimic.PREV"
    const val A_TOGGLE = "mimic.TOGGLE"
    const val A_NEXT = "mimic.NEXT"

    interface Controls {
        fun play()
        fun pause()
        fun next()
        fun prev()
        fun seek(pos: Long)
        fun stop()
    }

    @Volatile var controls: Controls? = null
    private var session: MediaSession? = null

    @Volatile private var silentRun = false
    private var silentThread: Thread? = null

    private fun ensure(ctx: Context): MediaSession {
        session?.let { return it }
        val s = MediaSession(ctx.applicationContext, "OriginIslandMimic")
        s.setCallback(object : MediaSession.Callback() {
            override fun onPlay() { controls?.play() }
            override fun onPause() { controls?.pause() }
            override fun onSkipToNext() { controls?.next() }
            override fun onSkipToPrevious() { controls?.prev() }
            override fun onSeekTo(pos: Long) { controls?.seek(pos) }
            override fun onStop() { controls?.stop() }
        })
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        s.setSessionActivity(open)
        session = s
        return s
    }

    fun publish(ctx: Context, t: Track) {
        val app = ctx.applicationContext
        val prefs = Prefs(app)
        val pl = prefs.lang == 0
        val s = ensure(app)

        val md = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, t.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, t.artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, t.album)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, t.durationMs)
        if (prefs.mirrorArtwork && t.art != null) {
            md.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, t.art)
        }
        s.setMetadata(md.build())

        val actions = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP
        val pos = if (prefs.mirrorPosition) t.posMs else PlaybackState.PLAYBACK_POSITION_UNKNOWN
        s.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(t.state, pos, t.speed, t.updateTime)
                .build()
        )
        s.isActive = true

        val nm = app.getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL, "Origin Island Mimic", NotificationManager.IMPORTANCE_LOW)
        ch.setShowBadge(false)
        ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        nm.createNotificationChannel(ch)

        val playing = t.state == PlaybackState.STATE_PLAYING
        fun act(icon: Int, title: String, action: String): Notification.Action {
            val pi = PendingIntent.getBroadcast(
                app, action.hashCode(),
                Intent(app, ActionReceiver::class.java).setAction(action),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            return Notification.Action.Builder(Icon.createWithResource(app, icon), title, pi).build()
        }

        val open = PendingIntent.getActivity(
            app, 0, Intent(app, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(app, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(t.title)
            .setContentText(t.artist)
            .setLargeIcon(if (prefs.mirrorArtwork) t.art else null)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .addAction(act(android.R.drawable.ic_media_previous, if (pl) "Poprzedni" else "Previous", A_PREV))
            .addAction(
                if (playing) act(android.R.drawable.ic_media_pause, if (pl) "Pauza" else "Pause", A_TOGGLE)
                else act(android.R.drawable.ic_media_play, if (pl) "Odtwórz" else "Play", A_TOGGLE)
            )
            .addAction(act(android.R.drawable.ic_media_next, if (pl) "Następny" else "Next", A_NEXT))
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(s.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
        try { nm.notify(NOTIF_ID, n) } catch (_: SecurityException) {}

        if (prefs.keepalive && playing) startSilent() else stopSilent()
    }

    fun clear(ctx: Context) {
        stopSilent()
        session?.isActive = false
        try {
            ctx.applicationContext.getSystemService(NotificationManager::class.java).cancel(NOTIF_ID)
        } catch (_: Exception) {}
    }

    fun release(ctx: Context) {
        clear(ctx)
        session?.release()
        session = null
    }

    /** Odtwarza ciszę, by system uznał sesję za faktycznie grającą. */
    private fun startSilent() {
        if (silentRun) return
        silentRun = true
        silentThread = Thread {
            try {
                val sr = 8000
                val min = AudioTrack.getMinBufferSize(
                    sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sr)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .build()
                    )
                    .setBufferSizeInBytes(min)
                    .build()
                track.play()
                val buf = ByteArray(min)
                while (silentRun) track.write(buf, 0, buf.size)
                track.stop()
                track.release()
            } catch (_: Exception) {
                silentRun = false
            }
        }.also { it.isDaemon = true; it.start() }
    }

    private fun stopSilent() {
        silentRun = false
        silentThread = null
    }
}
