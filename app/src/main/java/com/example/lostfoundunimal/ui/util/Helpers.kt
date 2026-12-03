package com.example.lostfoundunimal.ui.util

import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateFormats {
    private val locale = Locale("id", "ID")
    private val dateFmt = SimpleDateFormat("d MMMM yyyy", locale)
    private val timeFmt = SimpleDateFormat("HH.mm", locale)
    private val monthYearFmt = SimpleDateFormat("MMMM yyyy", locale)

    fun date(millis: Long): String = dateFmt.format(Date(millis))
    fun time(millis: Long): String = timeFmt.format(Date(millis))
    fun date(ts: Timestamp): String = dateFmt.format(ts.toDate())
    fun dateTime(ts: Timestamp): String =
        "${dateFmt.format(ts.toDate())} · ${timeFmt.format(ts.toDate())} WIB"
    fun monthYear(ts: Timestamp): String = monthYearFmt.format(ts.toDate())
}

// ---------- Edge-to-edge ----------

// Konten digambar sampai ke bawah status bar dan navigation bar di semua versi Android.
// darkHeader = true  -> ikon status bar putih (untuk header navy / foto gelap)
// darkHeader = false -> ikon status bar gelap (untuk latar terang)
fun ComponentActivity.setupEdgeToEdge(darkHeader: Boolean = true) {
    enableEdgeToEdge(
        statusBarStyle = if (darkHeader) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        },
        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    )
}

// Menambah padding sebesar tinggi status bar / navigation bar ke view ini (padding awal tetap dihitung).
fun View.applyInsetsPadding(top: Boolean = false, bottom: Boolean = false) {
    val l = paddingLeft
    val t = paddingTop
    val r = paddingRight
    val b = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        v.setPadding(
            l + bars.left,
            t + if (top) bars.top else 0,
            r + bars.right,
            b + if (bottom) bars.bottom else 0
        )
        insets
    }
    ViewCompat.requestApplyInsets(this)
}

// Sama seperti di atas, tapi lewat margin (untuk kartu melayang seperti navigasi bawah).
fun View.applyInsetsMargin(top: Boolean = false, bottom: Boolean = false) {
    val lp = layoutParams as ViewGroup.MarginLayoutParams
    val t = lp.topMargin
    val b = lp.bottomMargin
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        v.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = t + if (top) bars.top else 0
            bottomMargin = b + if (bottom) bars.bottom else 0
        }
        insets
    }
    ViewCompat.requestApplyInsets(this)
}

// ---------- Lain-lain ----------

// 0812... / +62812... -> 62812... (format untuk wa.me)
fun normalizeWaNumber(raw: String): String {
    val d = raw.filter { it.isDigit() }
    return when {
        d.startsWith("62") -> d
        d.startsWith("0") -> "62" + d.drop(1)
        else -> d
    }
}

// "Dinda Pratiwi" -> "DP", "Dinda" -> "D"
fun initials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
    }
}
