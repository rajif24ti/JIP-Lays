package com.example.jip_lays.data.model

import com.google.gson.annotations.SerializedName

data class KotakSaranModel(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("sekolah_id") val sekolahId: Long? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName(value = "sekolah", alternate = ["nama_sekolah", "namaSekolah"]) val namaSekolah: String,
    @Transient val jenjang: String? = "Sekolah Dasar (SD)",
    @SerializedName(value = "isi_saran", alternate = ["saran", "isiSaran"]) val isiSaran: String,
    @SerializedName("created_at") val createdAt: String? = null
)
