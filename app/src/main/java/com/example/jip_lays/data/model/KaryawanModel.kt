package com.example.jip_lays.data.model

import com.google.gson.annotations.SerializedName

data class KaryawanModel(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("nama") val nama: String,
    @SerializedName("divisi") val divisi: String,
    @SerializedName("jabatan") val jabatan: String? = null,
    @SerializedName(value = "no_telepon", alternate = ["telepon", "no_hp", "hp", "no_handphone", "handphone"]) val telepon: String? = null,
    @SerializedName("alamat") val alamat: String? = null,
    @SerializedName(value = "status_keaktifan", alternate = ["status", "statusKeaktifan", "status_karyawan"]) val statusKeaktifan: String? = "Aktif",
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)
