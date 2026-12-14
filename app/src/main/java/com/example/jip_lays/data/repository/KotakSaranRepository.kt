package com.example.jip_lays.data.repository

import com.example.jip_lays.data.model.KotakSaranModel
import com.example.jip_lays.data.network.SupabaseClient
import com.example.jip_lays.data.network.SupabaseConfig
import com.example.jip_lays.data.network.SupabaseErrorHandler
import com.example.jip_lays.data.network.SupabaseSession
import com.google.gson.JsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class KotakSaranRepository {

    suspend fun getSaran(token: String?): Result<List<KotakSaranModel>> = request {
        val response = SupabaseClient.kotakSaranService.getSaran(authHeader = authHeader(token))
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("GET /rest/v1/kotak_saran", response)
        }
        response.body() ?: error("Respons daftar kotak saran kosong")
    }

    suspend fun getSekolah(token: String?): Result<List<JsonObject>> = request {
        val response = SupabaseClient.kotakSaranService.getSekolah(authHeader = authHeader(token))
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("GET /rest/v1/sekolah", response)
        }
        response.body() ?: error("Respons daftar sekolah kosong")
    }

    suspend fun insertSaran(token: String?, model: KotakSaranModel): Result<KotakSaranModel> = request {
        val response = SupabaseClient.kotakSaranService.insertSaran(
            authHeader = authHeader(token),
            saran = model
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("POST /rest/v1/kotak_saran", response)
        }
        response.body()?.firstOrNull() ?: error("Supabase tidak mengembalikan saran yang dibuat")
    }

    suspend fun updateSaran(
        token: String?,
        id: Long,
        model: KotakSaranModel
    ): Result<KotakSaranModel> = request {
        val response = SupabaseClient.kotakSaranService.updateSaran(
            authHeader = authHeader(token),
            idFilter = "eq.$id",
            saran = model
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("PATCH /rest/v1/kotak_saran", response)
        }
        response.body()?.firstOrNull()
            ?: error("Saran $id tidak ditemukan atau tidak diizinkan untuk diperbarui")
    }

    suspend fun deleteSaran(token: String?, id: Long): Result<Unit> = request {
        val response = SupabaseClient.kotakSaranService.deleteSaran(
            authHeader = authHeader(token),
            idFilter = "eq.$id"
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("DELETE /rest/v1/kotak_saran", response)
        }
    }

    private suspend fun authHeader(token: String?): String {
        val validToken = SupabaseSession.validAccessToken(token)
        return "Bearer " + (validToken?.takeIf { it.isNotBlank() } ?: SupabaseConfig.ANON_KEY)
    }

    private suspend fun <T> request(block: suspend () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(block())
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Result.failure(SupabaseErrorHandler.formatThrowable(exception))
            }
        }
}
