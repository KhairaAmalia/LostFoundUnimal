package com.example.lostfoundunimal.ui.util

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

object DateFormats {
    private val fmt = SimpleDateFormat("d MMM yyyy", Locale("id", "ID"))
    fun format(ts: Timestamp): String = fmt.format(ts.toDate())
    fun format(millis: Long): String = fmt.format(java.util.Date(millis))
}

// Android 15+ menggambar aplikasi di bawah status bar/navigation bar. Ini memberi padding agar konten tidak tertutup.
fun View.applySystemBarsPadding() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        WindowInsetsCompat.CONSUMED
    }
}

// 0812... / +62812... -> 62812... (format untuk wa.me)
fun normalizeWaNumber(raw: String): String {
    val d = raw.filter { it.isDigit() }
    return when {
        d.startsWith("62") -> d
        d.startsWith("0") -> "62" + d.drop(1)
        else -> d
    }
}
