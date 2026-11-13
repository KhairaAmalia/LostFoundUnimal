package com.example.lostfoundunimal.model

import com.google.firebase.Timestamp

// Semua field punya nilai default supaya Firestore bisa membuat objek ini (butuh konstruktor kosong).
data class User(
    val nama: String = "",
    val email: String = "",
    val noHp: String = "",
    val createdAt: Timestamp = Timestamp.now()
)
