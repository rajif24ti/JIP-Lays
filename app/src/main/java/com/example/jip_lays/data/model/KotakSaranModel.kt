package com.example.jip_lays.data.model

import com.google.gson.annotations.SerializedName

/**
 * Payload tabel mobile.kotak_saran.
 * Seluruh field nullable agar PATCH dapat mengirim hanya field yang berubah.
 */
data class KotakSaranModel(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("sekolah") val sekolah: String? = null,
    @SerializedName("saran") val saran: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("nama_pengirim") val namaPengirim: String? = null,
    @SerializedName("role_pengirim") val rolePengirim: String? = null,
    @SerializedName("status") val status: String? = "Dikirim",
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)
