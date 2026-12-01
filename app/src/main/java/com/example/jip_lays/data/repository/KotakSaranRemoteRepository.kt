package com.example.jip_lays.data.repository

import com.example.jip_lays.data.model.KotakSaranModel
import com.example.jip_lays.data.network.SupabaseClient
import com.example.jip_lays.data.network.SupabaseConfig
import com.example.jip_lays.data.network.SupabaseErrorHandler
import com.example.jip_lays.data.network.SupabaseSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class KotakSaranRemoteRepository {

    suspend fun getKotakSaran(token: String?): Result<List<KotakSaranModel>> = request {
        val response = SupabaseClient.kotakSaranService.getKotakSaran(authHeader = authHeader(token))
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("GET /rest/v1/kotak_saran", response)
        }
        response.body() ?: error("Respons data kotak saran kosong")
    }

    suspend fun insertKotakSaran(token: String?, kotakSaran: KotakSaranModel): Result<KotakSaranModel> = request {
        val response = SupabaseClient.kotakSaranService.insertKotakSaran(
            authHeader = authHeader(token),
            kotakSaran = kotakSaran
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("POST /rest/v1/kotak_saran", response)
        }
        response.body()?.firstOrNull() ?: error("Supabase tidak mengembalikan data kotak saran yang dibuat")
    }

    suspend fun updateKotakSaran(token: String?, id: Long, kotakSaran: KotakSaranModel): Result<KotakSaranModel> = request {
        val response = SupabaseClient.kotakSaranService.updateKotakSaran(
            authHeader = authHeader(token),
            idFilter = "eq.$id",
            kotakSaran = kotakSaran
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("PATCH /rest/v1/kotak_saran", response)
        }
        response.body()?.firstOrNull() ?: error("Kotak saran $id tidak ditemukan saat diperbarui")
    }

    suspend fun deleteKotakSaran(token: String?, id: Long): Result<Boolean> = request {
        val response = SupabaseClient.kotakSaranService.deleteKotakSaran(
            authHeader = authHeader(token),
            idFilter = "eq.$id"
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("DELETE /rest/v1/kotak_saran", response)
        }
        true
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
