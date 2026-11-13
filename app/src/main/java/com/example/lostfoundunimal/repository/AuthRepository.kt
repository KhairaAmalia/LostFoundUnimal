package com.example.lostfoundunimal.data.repository

import com.example.lostfoundunimal.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun login(email: String, password: String, onResult: (Result<Unit>) -> Unit) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    // Buat akun di Firebase Auth, lalu simpan profil ke koleksi "users" (ID dokumen = UID).
    fun register(user: User, password: String, onResult: (Result<Unit>) -> Unit) {
        auth.createUserWithEmailAndPassword(user.email, password)
            .addOnSuccessListener { res ->
                val uid = res.user?.uid
                if (uid == null) {
                    onResult(Result.failure(IllegalStateException("UID kosong")))
                    return@addOnSuccessListener
                }
                db.collection("users").document(uid).set(user)
                    .addOnSuccessListener { onResult(Result.success(Unit)) }
                    .addOnFailureListener { onResult(Result.failure(it)) }
            }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun logout() = auth.signOut()
}
