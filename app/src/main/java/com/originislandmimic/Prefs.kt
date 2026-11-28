package com.originislandmimic

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("mimic", Context.MODE_PRIVATE)

    private fun b(k: String, d: Boolean) = sp.getBoolean(k, d)
    private fun putB(k: String, v: Boolean) = sp.edit().putBoolean(k, v).apply()

    var enabled: Boolean
        get() = b("enabled", true)
        set(v) = putB("enabled", v)

    var mirrorPosition: Boolean
        get() = b("mirrorPosition", true)
        set(v) = putB("mirrorPosition", v)

    var mirrorArtwork: Boolean
        get() = b("mirrorArtwork", true)
        set(v) = putB("mirrorArtwork", v)

    var keepAfterPause: Boolean
        get() = b("keepAfterPause", true)
        set(v) = putB("keepAfterPause", v)

    /** Cicha ścieżka audio – system myśli, że "Apple Music" faktycznie gra. */
    var keepalive: Boolean
        get() = b("keepalive", false)
        set(v) = putB("keepalive", v)

    var animations: Boolean
        get() = b("animations", true)
        set(v) = putB("animations", v)

    var accent: Int
        get() = sp.getInt("accent", 0)
        set(v) = sp.edit().putInt("accent", v).apply()

    var blur: Float
        get() = sp.getFloat("blur", 40f)
        set(v) = sp.edit().putFloat("blur", v).apply()

    /** 0 = Polski, 1 = English */
    var lang: Int
        get() = sp.getInt("lang", 0)
        set(v) = sp.edit().putInt("lang", v).apply()
}
