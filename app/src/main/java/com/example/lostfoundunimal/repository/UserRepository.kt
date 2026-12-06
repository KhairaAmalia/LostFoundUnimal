package com.example.lostfoundunimal.data.repository

import com.example.lostfoundunimal.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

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
    fun updateProfile(nama: String, noHp: String, onResult: (Result<Unit>) -> Unit) =
        merge(mapOf("nama" to nama, "noHp" to noHp), onResult)

    fun updateFoto(base64: String, onResult: (Result<Unit>) -> Unit) =
        merge(mapOf("foto" to base64), onResult)
    private fun merge(data: Map<String, Any>, onResult: (Result<Unit>) -> Unit) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onResult(Result.failure(IllegalStateException("Belum login")))
            return
        }
        db.collection("users").document(uid).set(data, SetOptions.merge())
            .addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }
}
