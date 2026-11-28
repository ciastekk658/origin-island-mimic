package com.originislandmimic

import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableStateFlow

/** Dane, które publikujemy do wyspy. */
data class Track(
    val title: String,
    val artist: String,
    val album: String,
    val art: Bitmap?,
    val durationMs: Long,
    val state: Int,
    val posMs: Long,
    val speed: Float,
    val updateTime: Long
)

/** Co aktualnie widzi UI. */
data class NowPlaying(
    val title: String,
    val artist: String,
    val art: Bitmap?,
    val sourceLabel: String,
    val playing: Boolean
)

object MimicState {
    val now = MutableStateFlow<NowPlaying?>(null)
    val connected = MutableStateFlow(false)
}
