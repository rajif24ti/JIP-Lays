package com.example.jip_lays.data.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object SupabaseClient {

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit
        get() = Retrofit.Builder()
            .baseUrl(SupabaseConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    val authService: AuthService by lazy {
        retrofit.create(AuthService::class.java)
    }

    val userService: UserService by lazy {
        retrofit.create(UserService::class.java)
    }

    val karyawanService: KaryawanService by lazy {
        retrofit.create(KaryawanService::class.java)
    }

    val produksiService: ProduksiService by lazy {
        retrofit.create(ProduksiService::class.java)
    }

    val storageService: StorageService by lazy {
        retrofit.create(StorageService::class.java)
    }

    val laporanKerusakanService: LaporanKerusakanService by lazy {
        retrofit.create(LaporanKerusakanService::class.java)
    }

    val kotakSaranService: KotakSaranService by lazy {
        retrofit.create(KotakSaranService::class.java)
    }
}
