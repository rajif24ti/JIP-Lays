package com.example.jip_lays.data.model

import com.google.gson.annotations.SerializedName

/**
 * Payload kanonis tabel mobile.kotak_saran.
 * Migration proyek menambahkan kolom yang konsisten agar request tidak lagi
 * berganti-ganti antara nama_sekolah dan sekolah.
 */
data class KotakSaranModel(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("sekolah") val sekolah: String,
    @SerializedName("saran") val saran: String,
    @SerializedName("user_id") val userId: String,
    @SerializedName("nama_pengirim") val namaPengirim: String? = null,
    @SerializedName("role_pengirim") val rolePengirim: String? = null,
    @SerializedName("status") val status: String = "Dikirim",
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)
