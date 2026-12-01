package com.example.jip_lays.data.repository

import com.example.jip_lays.data.model.SekolahModel
import com.example.jip_lays.data.network.SupabaseClient
import com.example.jip_lays.data.network.SupabaseConfig
import com.example.jip_lays.data.network.SupabaseErrorHandler
import com.example.jip_lays.data.network.SupabaseSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SekolahRemoteRepository {

    suspend fun getSekolah(token: String?): Result<List<SekolahModel>> = request {
        val response = SupabaseClient.sekolahService.getSekolah(authHeader = authHeader(token))
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("GET /rest/v1/sekolah", response)
        }
        response.body() ?: error("Respons data sekolah kosong")
    }

    suspend fun insertSekolah(token: String?, sekolah: SekolahModel): Result<SekolahModel> = request {
        val response = SupabaseClient.sekolahService.insertSekolah(
            authHeader = authHeader(token),
            sekolah = sekolah
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("POST /rest/v1/sekolah", response)
        }
        response.body()?.firstOrNull() ?: error("Supabase tidak mengembalikan data sekolah yang dibuat")
    }

    suspend fun updateSekolah(token: String?, id: Long, sekolah: SekolahModel): Result<SekolahModel> = request {
        val response = SupabaseClient.sekolahService.updateSekolah(
            authHeader = authHeader(token),
            idFilter = "eq.$id",
            sekolah = sekolah
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("PATCH /rest/v1/sekolah", response)
        }
        response.body()?.firstOrNull() ?: error("Sekolah $id tidak ditemukan saat diperbarui")
    }

    suspend fun deleteSekolah(token: String?, id: Long): Result<Boolean> = request {
        val response = SupabaseClient.sekolahService.deleteSekolah(
            authHeader = authHeader(token),
            idFilter = "eq.$id"
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("DELETE /rest/v1/sekolah", response)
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
