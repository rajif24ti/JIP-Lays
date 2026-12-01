package com.example.jip_lays.data.network

import com.example.jip_lays.data.model.SekolahModel
import retrofit2.Response
import retrofit2.http.*

interface SekolahService {

    @GET("rest/v1/sekolah")
    suspend fun getSekolah(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Accept-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Query("order") order: String = "id.desc"
    ): Response<List<SekolahModel>>

    @POST("rest/v1/sekolah")
    suspend fun insertSekolah(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Header("Prefer") prefer: String = "return=representation",
        @Body sekolah: SekolahModel
    ): Response<List<SekolahModel>>

    @PATCH("rest/v1/sekolah")
    suspend fun updateSekolah(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body sekolah: SekolahModel
    ): Response<List<SekolahModel>>

    @DELETE("rest/v1/sekolah")
    suspend fun deleteSekolah(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Query("id") idFilter: String
    ): Response<Void>
}
