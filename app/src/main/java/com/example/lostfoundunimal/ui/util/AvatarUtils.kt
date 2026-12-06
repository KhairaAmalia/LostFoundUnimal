package com.example.lostfoundunimal.ui.util

import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible
import com.example.lostfoundunimal.model.User

// Ada foto -> tampilkan foto bulat. Belum ada -> tampilkan inisial.
fun bindAvatar(photo: ImageView, initialsView: TextView, user: User) {
    val bmp = ImageUtils.fromBase64("avatar", user.foto)
    if (bmp != null) {
        photo.setImageBitmap(bmp)
        photo.isVisible = true
        initialsView.isVisible = false
    } else {
        photo.isVisible = false
        initialsView.isVisible = true
        initialsView.text = initials(user.nama)
    }
}