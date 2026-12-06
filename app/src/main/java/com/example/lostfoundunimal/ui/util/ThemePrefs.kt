package com.example.lostfoundunimal.ui.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemePrefs {
    const val LIGHT = 1
    const val DARK = 2
    const val SYSTEM = 0

    private const val PREFS = "ketemu_prefs"
    private const val KEY = "theme_mode"

    // Bawaan: terang (sesuai desain). Pengguna bisa memilih gelap atau ikuti sistem.
    fun get(ctx: Context): Int =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, LIGHT)

    fun set(ctx: Context, mode: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, mode).apply()
        apply(mode)
    }

    fun apply(mode: Int) {
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                DARK -> AppCompatDelegate.MODE_NIGHT_YES
                SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                else -> AppCompatDelegate.MODE_NIGHT_NO
            }
        )
    }
}