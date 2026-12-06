package com.example.lostfoundunimal.data.repository

import com.example.lostfoundunimal.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.auth.GoogleAuthProvider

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

    fun resetPassword(email: String, onResult: (Result<Unit>) -> Unit) {
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    // Masuk dengan Google. Pengguna baru otomatis dibuatkan dokumen "users"
// (nomor HP kosong, bisa diisi lewat Edit profil).
    fun loginWithGoogle(idToken: String, onResult: (Result<Unit>) -> Unit) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnSuccessListener { res ->
                val fu = res.user
                if (fu == null) {
                    onResult(Result.failure(IllegalStateException("UID kosong")))
                    return@addOnSuccessListener
                }
                val ref = db.collection("users").document(fu.uid)
                ref.get()
                    .addOnSuccessListener { snap ->
                        if (snap.exists()) {
                            onResult(Result.success(Unit))
                        } else {
                            val user = User(nama = fu.displayName.orEmpty(), email = fu.email.orEmpty())
                            ref.set(user)
                                .addOnSuccessListener { onResult(Result.success(Unit)) }
                                .addOnFailureListener { onResult(Result.failure(it)) }
                        }
                    }
                    .addOnFailureListener { onResult(Result.failure(it)) }
            }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }
}
