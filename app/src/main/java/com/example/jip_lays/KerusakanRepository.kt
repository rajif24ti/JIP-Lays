package com.example.jip_lays

/**
 * Kompatibilitas untuk komponen lama.
 * Data laporan aktif sekarang dibaca dan ditulis melalui
 * LaporanKerusakanRepository ke Supabase, bukan disimpan dalam memori.
 */
object KerusakanRepository {
    val daftarKerusakan = mutableListOf<KerusakanModel>()
}
