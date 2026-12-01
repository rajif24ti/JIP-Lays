package com.example.jip_lays.data.model

import com.google.gson.annotations.SerializedName

data class LaporanKerusakanModel(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("nama_peralatan") val namaPeralatan: String,
    @SerializedName(value = "lokasi", alternate = ["lokasi_divisi", "divisi"]) val lokasiDivisi: String,
    @SerializedName("deskripsi") val deskripsi: String,
    @SerializedName(value = "tingkat_kerusakan", alternate = ["tingkat_kepentingan", "prioritas"]) val tingkatKepentingan: String,
    @SerializedName(value = "gambar_url", alternate = ["photo_path", "photoPath"]) val photoPath: String? = null,
    @SerializedName(value = "tanggal_laporan", alternate = ["tanggal"]) val tanggal: String? = null,
    @SerializedName("status") val status: String? = "Dilaporkan",
    @SerializedName("created_at") val createdAt: String? = null
)
