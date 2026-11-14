package com.example.lostfoundunimal.model

import com.google.firebase.Timestamp

// Semua field punya nilai default supaya Firestore bisa membuat objek ini (butuh konstruktor kosong).
// Versi Minggu 2: menambah field role (dipakai untuk fitur admin ringan di bonus nanti).
data class User(
    val nama: String = "",
    val email: String = "",
    val noHp: String = "",
    val role: String = "mahasiswa",
    val createdAt: Timestamp = Timestamp.now()
)
