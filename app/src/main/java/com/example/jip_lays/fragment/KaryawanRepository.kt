package com.example.jip_lays.fragment

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class AbsensiHariIni(
    val tanggal: String,
    val jamMasuk: String?,
    val jamPulang: String?
)

object KaryawanRepository {

    val daftarDivisi = listOf(
        "Divisi Produksi",
        "Divisi Pengemasan & Pemorsian",
        "Divisi Distribusi",
        "Divisi Kebersihan",
        "Divisi Logistik/Persiapan"
    )

    fun dateKey(targetIsoDate: String? = null): String {
        if (!targetIsoDate.isNullOrBlank()) return targetIsoDate
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }.format(Date())
    }

    fun tanggalHariIni(): String =
        SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }.format(Date())

    fun waktuSekarang(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }.format(Date())

    fun absensiHariIni(context: Context, nama: String, targetIsoDate: String? = null): AbsensiHariIni {
        val preferences = context.getSharedPreferences("karyawan_absensi", Context.MODE_PRIVATE)
        val dKey = dateKey(targetIsoDate)
        val key = "${dKey}_$nama"
        return AbsensiHariIni(
            tanggal = dKey,
            jamMasuk = preferences.getString("${key}_masuk", null),
            jamPulang = preferences.getString("${key}_pulang", null)
        )
    }

    fun catatJamMasuk(context: Context, nama: String, targetIsoDate: String? = null): Boolean =
        catatWaktu(context, nama, "masuk", targetIsoDate)

    fun catatJamPulang(context: Context, nama: String, targetIsoDate: String? = null): Boolean =
        catatWaktu(context, nama, "pulang", targetIsoDate)

    fun updateAbsensi(context: Context, nama: String, jamMasuk: String?, jamPulang: String?, targetIsoDate: String? = null) {
        val preferences = context.getSharedPreferences("karyawan_absensi", Context.MODE_PRIVATE)
        val dKey = dateKey(targetIsoDate)
        val key = "${dKey}_$nama"
        val editor = preferences.edit()
        if (!jamMasuk.isNullOrBlank()) editor.putString("${key}_masuk", jamMasuk) else editor.remove("${key}_masuk")
        if (!jamPulang.isNullOrBlank()) editor.putString("${key}_pulang", jamPulang) else editor.remove("${key}_pulang")
        editor.apply()
    }

    fun hapusAbsensi(context: Context, nama: String, targetIsoDate: String? = null) {
        val preferences = context.getSharedPreferences("karyawan_absensi", Context.MODE_PRIVATE)
        val dKey = dateKey(targetIsoDate)
        val key = "${dKey}_$nama"
        preferences.edit()
            .remove("${key}_masuk")
            .remove("${key}_pulang")
            .apply()
    }

    private fun catatWaktu(context: Context, nama: String, jenis: String, targetIsoDate: String? = null): Boolean {
        val preferences = context.getSharedPreferences("karyawan_absensi", Context.MODE_PRIVATE)
        val dKey = dateKey(targetIsoDate)
        val key = "${dKey}_$nama"
        val waktuKey = "${key}_$jenis"
        if (preferences.contains(waktuKey)) return false
        return preferences.edit().putString(waktuKey, waktuSekarang()).commit()
    }
}
