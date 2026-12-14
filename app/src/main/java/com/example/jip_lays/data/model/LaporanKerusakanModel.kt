package com.example.jip_lays.data.model

import com.google.gson.annotations.SerializedName

/**
 * Model untuk tabel mobile.laporan_kerusakan.
 * Nama properti JSON mengikuti kolom tabel Supabase yang terlihat pada Table Editor.
 */
data class LaporanKerusakanModel(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("nama_peralatan") val namaPeralatan: String,
    @SerializedName("lokasi") val lokasi: String,
    @SerializedName("deskripsi") val deskripsi: String,
    @SerializedName("gambar_url") val gambarUrl: String? = null,
    @SerializedName("tanggal_laporan") val tanggalLaporan: String,
    @SerializedName("tingkat_kerusakan") val tingkatKerusakan: String,
    @SerializedName("status") val status: String = "Baru"
)
