package com.example.jip_lays.data.network

import com.example.jip_lays.data.model.MenuGiziModel
import retrofit2.Response
import retrofit2.http.*

interface MenuGiziService {

    @GET("rest/v1/menu_gizi")
    suspend fun getMenuGizi(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Accept-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Query("produksi_id") filterProduksiId: String? = null
    ): Response<List<MenuGiziModel>>

    @POST("rest/v1/menu_gizi")
    suspend fun insertMenuGizi(
        @Header("apikey") apiKey: String = SupabaseConfig.ANON_KEY,
        @Header("Authorization") authHeader: String,
        @Header("Content-Profile") schema: String = SupabaseConfig.SCHEMA,
        @Header("Prefer") prefer: String = "return=representation",
        @Body menuGizi: MenuGiziModel
    ): Response<List<MenuGiziModel>>
}
