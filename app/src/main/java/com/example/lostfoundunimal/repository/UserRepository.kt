package com.example.lostfoundunimal.data.repository

import com.example.lostfoundunimal.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class UserRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun getProfile(onResult: (Result<User>) -> Unit) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onResult(Result.failure(IllegalStateException("Belum login")))
            return
        }
        db.collection("users").document(uid).get()
            .addOnSuccessListener { onResult(Result.success(it.toObject(User::class.java) ?: User())) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }
}
