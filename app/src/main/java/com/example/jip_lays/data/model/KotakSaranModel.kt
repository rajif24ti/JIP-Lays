package com.example.jip_lays.data.model

import com.google.gson.annotations.SerializedName

data class KotakSaranModel(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("sekolah_id") val sekolahId: Long? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName(value = "sekolah", alternate = ["nama_sekolah", "namaSekolah"]) val namaSekolah: String,
    @Transient val jenjang: String? = "Sekolah Dasar (SD)",
    @SerializedName("isi_saran") val isiSaran: String? = null,
    @SerializedName("saran") val saranLegacy: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
) {
    fun isiSaranTampil(): String =
        isiSaran?.takeIf { it.isNotBlank() }
            ?: saranLegacy?.takeIf { it.isNotBlank() }
            ?: ""
}
