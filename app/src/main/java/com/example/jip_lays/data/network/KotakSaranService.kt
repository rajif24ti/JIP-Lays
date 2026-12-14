package com.example.jip_lays.data.network

import com.example.jip_lays.data.model.KotakSaranModel
import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.*

interface KotakSaranService {

    @GET("rest/v1/kotak_saran")
    suspend fun getSaran(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Accept-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Query("order") order: String = "created_at.desc,id.desc"
    ): Response<List<KotakSaranModel>>

    @POST("rest/v1/kotak_saran")
    suspend fun insertSaran(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Header("Prefer") prefer: String = "return=representation",
        @Body saran: KotakSaranModel
    ): Response<List<KotakSaranModel>>

    @PATCH("rest/v1/kotak_saran")
    suspend fun updateSaran(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Header("Prefer") prefer: String = "return=representation",
        @Query("id") idFilter: String,
        @Body saran: KotakSaranModel
    ): Response<List<KotakSaranModel>>

    @DELETE("rest/v1/kotak_saran")
    suspend fun deleteSaran(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Query("id") idFilter: String
    ): Response<Void>

    @GET("rest/v1/sekolah")
    suspend fun getSekolah(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Accept-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Query("order") order: String = "id.asc"
    ): Response<List<JsonObject>>
}
