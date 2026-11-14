package com.example.lostfoundunimal.data.repository

import com.example.lostfoundunimal.model.Item
import com.example.lostfoundunimal.model.Status
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

class ItemRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val col get() = db.collection("items")

    // Realtime: daftar otomatis berubah saat data di Firestore berubah.
    fun listenAll(onResult: (Result<List<Item>>) -> Unit): ListenerRegistration =
        col.orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, e ->
                if (e != null || snap == null) {
                    onResult(Result.failure(e ?: IllegalStateException("Snapshot kosong")))
                    return@addSnapshotListener
                }
                // Cache kosong saat offline belum tentu "tidak ada data": tunggu data server (ViewModel punya timeout).
                if (snap.metadata.isFromCache && snap.isEmpty) return@addSnapshotListener
                onResult(Result.success(snap.toObjects(Item::class.java)))
            }

    fun listenOne(id: String, onResult: (Result<Item?>) -> Unit): ListenerRegistration =
        col.document(id).addSnapshotListener { snap, e ->
            if (e != null || snap == null) {
                onResult(Result.failure(e ?: IllegalStateException("Snapshot kosong")))
                return@addSnapshotListener
            }
            onResult(Result.success(snap.toObject(Item::class.java)))
        }

    fun add(item: Item, onResult: (Result<Unit>) -> Unit) {
        col.add(item).report(onResult)
    }

    fun update(id: String, fields: Map<String, Any?>, onResult: (Result<Unit>) -> Unit) {
        col.document(id).update(fields).report(onResult)
    }

    fun delete(id: String, onResult: (Result<Unit>) -> Unit) {
        col.document(id).delete().report(onResult)
    }

    // Klaim: hanya mengubah 3 field ini (sesuai aturan keamanan Firestore).
    fun claim(id: String, uid: String, onResult: (Result<Unit>) -> Unit) {
        update(
            id,
            mapOf(
                "status" to Status.DIKLAIM,
                "diklaimOleh" to uid,
                "diklaimPada" to Timestamp.now()
            ),
            onResult
        )
    }

    fun markDone(id: String, onResult: (Result<Unit>) -> Unit) {
        update(id, mapOf("status" to Status.SELESAI), onResult)
    }

    private fun <T> Task<T>.report(onResult: (Result<Unit>) -> Unit) {
        addOnSuccessListener { onResult(Result.success(Unit)) }
        addOnFailureListener { onResult(Result.failure(it)) }
    }
}
