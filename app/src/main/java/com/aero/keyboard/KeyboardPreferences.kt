package com.aero.keyboard

import android.content.Context

object KeyboardPreferences {
    private const val FILE = "aero_keyboard_settings"
    private fun prefs(c: Context) = c.getSharedPreferences(FILE, 0)

    fun opacity(c: Context) = prefs(c).getInt("opacity", 70)
    fun setOpacity(c: Context, v: Int) =
        prefs(c).edit().putInt("opacity", v.coerceIn(30, 100)).apply()

    fun keyHeightDp(c: Context) = prefs(c).getInt("key_height_dp", 62)
    fun setKeyHeightDp(c: Context, v: Int) =
        prefs(c).edit().putInt("key_height_dp", v.coerceIn(50, 80)).apply()

    fun sound(c: Context) = prefs(c).getBoolean("sound", false)
    fun setSound(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("sound", v).apply()

    fun vibration(c: Context) = prefs(c).getBoolean("vibration", true)
    fun setVibration(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("vibration", v).apply()

    fun oneHanded(c: Context) = prefs(c).getInt("one_handed", 0)
    fun setOneHanded(c: Context, v: Int) =
        prefs(c).edit().putInt("one_handed", v.coerceIn(0, 2)).apply()

    fun language(c: Context) = prefs(c).getString("language", "en") ?: "en"
    fun setLanguage(c: Context, v: String) =
        prefs(c).edit().putString("language", v).apply()

    fun theme(c: Context) = prefs(c).getString("theme", "dark") ?: "dark"
    fun setTheme(c: Context, v: String) =
        prefs(c).edit().putString("theme", v).apply()

    fun numberRow(c: Context) = prefs(c).getBoolean("number_row", true)
    fun setNumberRow(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("number_row", v).apply()

    fun autoCapital(c: Context) = prefs(c).getBoolean("auto_capital", true)
    fun setAutoCapital(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("auto_capital", v).apply()

    fun doubleSpacePeriod(c: Context) = prefs(c).getBoolean("double_space_period", true)
    fun setDoubleSpacePeriod(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("double_space_period", v).apply()

    fun keyPreview(c: Context) = prefs(c).getBoolean("key_preview", true)
    fun setKeyPreview(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("key_preview", v).apply()

    fun spaceSwipeCursor(c: Context) = prefs(c).getBoolean("space_swipe_cursor", true)
    fun setSpaceSwipeCursor(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("space_swipe_cursor", v).apply()

    // --- batch 2 features ---
    fun incognito(c: Context) = prefs(c).getBoolean("incognito", false)
    fun setIncognito(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("incognito", v).apply()

    fun hideToolbar(c: Context) = prefs(c).getBoolean("hide_toolbar", false)
    fun setHideToolbar(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("hide_toolbar", v).apply()

    /** blue | green | orange | purple */
    fun accent(c: Context) = prefs(c).getString("accent", "blue") ?: "blue"
    fun setAccent(c: Context, v: String) =
        prefs(c).edit().putString("accent", v).apply()

    fun keyBorder(c: Context) = prefs(c).getBoolean("key_border", false)
    fun setKeyBorder(c: Context, v: Boolean) =
        prefs(c).edit().putBoolean("key_border", v).apply()

    fun clipboardHistory(c: Context): List<String> {
        if (incognito(c)) return emptyList()
        val raw = prefs(c).getString("clip_history", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").filter { it.isNotBlank() }.take(30)
    }

    fun addClipboard(c: Context, text: String) {
        if (incognito(c) || text.isBlank()) return
        val list = clipboardHistory(c).toMutableList()
        list.remove(text)
        list.add(0, text.take(500))
        while (list.size > 30) list.removeAt(list.lastIndex)
        prefs(c).edit().putString("clip_history", list.joinToString("\n")).apply()
    }

    fun clearClipboard(c: Context) =
        prefs(c).edit().putString("clip_history", "").apply()

    fun recentEmojis(c: Context): List<String> {
        if (incognito(c)) return emptyList()
        val raw = prefs(c).getString("recent_emoji", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("\t").filter { it.isNotBlank() }.take(24)
    }

    fun addRecentEmoji(c: Context, emoji: String) {
        if (incognito(c)) return
        val list = recentEmojis(c).toMutableList()
        list.remove(emoji)
        list.add(0, emoji)
        while (list.size > 24) list.removeAt(list.lastIndex)
        prefs(c).edit().putString("recent_emoji", list.joinToString("\t")).apply()
    }

    fun phrases(c: Context): List<String> {
        val raw = prefs(c).getString("phrases", defaultPhrases()) ?: defaultPhrases()
        return raw.split("\n").filter { it.isNotBlank() }.take(20)
    }

    fun setPhrases(c: Context, list: List<String>) {
        prefs(c).edit().putString("phrases", list.take(20).joinToString("\n")).apply()
    }

    private fun defaultPhrases() = listOf(
        "Xin chào!",
        "Cảm ơn bạn.",
        "Tôi sẽ liên hệ lại sau.",
        "Ok, được rồi.",
        "Địa chỉ của tôi là:",
        "Số điện thoại:"
    ).joinToString("\n")
}
