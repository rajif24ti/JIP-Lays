package com.example.jip_lays.data.network

import com.example.jip_lays.data.model.LaporanKerusakanModel
import retrofit2.Response
import retrofit2.http.*

interface LaporanKerusakanService {

    @GET("rest/v1/laporan_kerusakan")
    suspend fun getLaporan(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Accept-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Query("order") order: String = "tanggal_laporan.desc,id.desc"
    ): Response<List<LaporanKerusakanModel>>

    @POST("rest/v1/laporan_kerusakan")
    suspend fun insertLaporan(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Header("Prefer") prefer: String = "return=representation",
        @Body laporan: LaporanKerusakanModel
    ): Response<List<LaporanKerusakanModel>>

    @PATCH("rest/v1/laporan_kerusakan")
    suspend fun updateLaporan(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body laporan: LaporanKerusakanModel
    ): Response<List<LaporanKerusakanModel>>

    @DELETE("rest/v1/laporan_kerusakan")
    suspend fun deleteLaporan(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Query("id") idFilter: String
    ): Response<Void>
}
