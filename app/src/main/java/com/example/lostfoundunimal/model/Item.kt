package com.example.lostfoundunimal.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

object Tipe {
    const val HILANG = "hilang"
    const val DITEMUKAN = "ditemukan"
}

object Status {
    const val AKTIF = "aktif"
    const val DIKLAIM = "diklaim"
    const val SELESAI = "selesai"
}

object Kategori {
    val semua = listOf("Dompet", "HP", "Kunci", "Tas", "Dokumen", "Lainnya")
}

// Entitas utama (Laporan Barang). Semua field punya default supaya Firestore bisa membuat objeknya.
data class Item(
    @DocumentId val id: String = "",
    val nama: String = "",
    val deskripsi: String = "",
    val kategori: String = "",
    val lokasi: String = "",
    val tanggal: Timestamp = Timestamp.now(),
    val tipe: String = Tipe.HILANG,
    val status: String = Status.AKTIF,
    // Foto disimpan sebagai teks Base64 (JPEG kecil) langsung di dokumen, supaya tidak perlu Firebase Storage.
    val fotoBase64: String = "",
    val kontak: String = "",
    val lokasiPenyimpanan: String = "",
    val userId: String = "",
    val namaPelapor: String = "",
    val diklaimOleh: String = "",
    val diklaimPada: Timestamp? = null,
    val createdAt: Timestamp = Timestamp.now()
)
