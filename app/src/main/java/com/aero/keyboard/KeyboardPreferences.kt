package com.aero.keyboard

import android.content.Context

object KeyboardPreferences {
    private const val FILE = "aero_keyboard_settings"
    private fun prefs(c: Context) = c.getSharedPreferences(FILE, 0)

    fun opacity(c: Context) = prefs(c).getInt("opacity", 70)
    fun setOpacity(c: Context, v: Int) =
        prefs(c).edit().putInt("opacity", v.coerceIn(30, 100)).apply()

    fun keyHeightDp(c: Context) = prefs(c).getInt("key_height_dp", 56)
    fun setKeyHeightDp(c: Context, v: Int) =
        prefs(c).edit().putInt("key_height_dp", v.coerceIn(44, 72)).apply()

    fun sound(c: Context) = prefs(c).getBoolean("sound", false)
    fun setSound(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("sound", v).apply()

    fun vibration(c: Context) = prefs(c).getBoolean("vibration", true)
    fun setVibration(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("vibration", v).apply()

    /** 0 = full, 1 = left, 2 = right */
    fun oneHanded(c: Context) = prefs(c).getInt("one_handed", 0)
    fun setOneHanded(c: Context, v: Int) =
        prefs(c).edit().putInt("one_handed", v.coerceIn(0, 2)).apply()

    fun language(c: Context) = prefs(c).getString("language", "en") ?: "en"
    fun setLanguage(c: Context, v: String) =
        prefs(c).edit().putString("language", v).apply()

    fun theme(c: Context) = prefs(c).getString("theme", "dark") ?: "dark"
    fun setTheme(c: Context, v: String) =
        prefs(c).edit().putString("theme", v).apply()

    // Clipboard history (newline-separated, newest first, max 30)
    fun clipboardHistory(c: Context): List<String> {
        val raw = prefs(c).getString("clip_history", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").filter { it.isNotBlank() }.take(30)
    }

    fun addClipboard(c: Context, text: String) {
        if (text.isBlank()) return
        val list = clipboardHistory(c).toMutableList()
        list.remove(text)
        list.add(0, text.take(500))
        while (list.size > 30) list.removeAt(list.lastIndex)
        prefs(c).edit().putString("clip_history", list.joinToString("\n")).apply()
    }

    fun clearClipboard(c: Context) =
        prefs(c).edit().putString("clip_history", "").apply()
}
