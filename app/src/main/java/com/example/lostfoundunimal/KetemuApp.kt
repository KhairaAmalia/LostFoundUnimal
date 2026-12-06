package com.example.lostfoundunimal

import android.app.Application
import com.example.lostfoundunimal.ui.util.ThemePrefs

class KetemuApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemePrefs.apply(ThemePrefs.get(this))
    }
}