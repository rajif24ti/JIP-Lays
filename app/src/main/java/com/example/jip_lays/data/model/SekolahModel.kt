package com.example.jip_lays.data.model

import com.google.gson.annotations.SerializedName

data class SekolahModel(
    @SerializedName("id") val id: Long? = null,
    @SerializedName(value = "nama_sekolah", alternate = ["nama"]) val namaSekolah: String,
    @SerializedName("jenjang") val jenjang: String? = "Sekolah Dasar (SD)",
    @SerializedName("alamat") val alamat: String? = null,
    @SerializedName("kontak_person") val kontakPerson: String? = null,
    @SerializedName("no_telepon") val noTelepon: String? = null,
    @SerializedName("penanggung_jawab_user_id") val penanggungJawabUserId: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)
