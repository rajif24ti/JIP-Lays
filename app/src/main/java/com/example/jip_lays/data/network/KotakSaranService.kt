package com.example.jip_lays.data.network

import com.example.jip_lays.data.model.KotakSaranModel
import retrofit2.Response
import retrofit2.http.*

interface KotakSaranService {

    @GET("rest/v1/kotak_saran")
    suspend fun getKotakSaran(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Accept-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Query("order") order: String = "id.desc"
    ): Response<List<KotakSaranModel>>

    @POST("rest/v1/kotak_saran")
    suspend fun insertKotakSaran(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Header("Prefer") prefer: String = "return=representation",
        @Body kotakSaran: KotakSaranModel
    ): Response<List<KotakSaranModel>>

    @PATCH("rest/v1/kotak_saran")
    suspend fun updateKotakSaran(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body kotakSaran: KotakSaranModel
    ): Response<List<KotakSaranModel>>

    @DELETE("rest/v1/kotak_saran")
    suspend fun deleteKotakSaran(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Query("id") idFilter: String
    ): Response<Void>
}
