package com.aero.keyboard

import android.content.Context

object KeyboardPreferences {
    private const val FILE = "aero_keyboard_settings"
    fun opacity(c: Context) = c.getSharedPreferences(FILE, 0).getInt("opacity", 70)
    fun setOpacity(c: Context, v: Int) { c.getSharedPreferences(FILE, 0).edit().putInt("opacity", v.coerceIn(0, 100)).apply() }
    fun sound(c: Context) = c.getSharedPreferences(FILE, 0).getBoolean("sound", false)
    fun setSound(c: Context, v: Boolean) { c.getSharedPreferences(FILE, 0).edit().putBoolean("sound", v).apply() }
    fun vibration(c: Context) = c.getSharedPreferences(FILE, 0).getBoolean("vibration", true)
    fun setVibration(c: Context, v: Boolean) { c.getSharedPreferences(FILE, 0).edit().putBoolean("vibration", v).apply() }
}
