package com.example.jip_lays.data.repository

import com.example.jip_lays.data.model.LaporanKerusakanModel
import com.example.jip_lays.data.network.SupabaseClient
import com.example.jip_lays.data.network.SupabaseConfig
import com.example.jip_lays.data.network.SupabaseErrorHandler
import com.example.jip_lays.data.network.SupabaseSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LaporanKerusakanRemoteRepository {

    suspend fun getLaporanKerusakan(token: String?): Result<List<LaporanKerusakanModel>> = request {
        val response = SupabaseClient.laporanKerusakanService.getLaporanKerusakan(authHeader = authHeader(token))
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("GET /rest/v1/laporan_kerusakan", response)
        }
        response.body() ?: error("Respons laporan kerusakan kosong")
    }

    suspend fun insertLaporanKerusakan(token: String?, laporan: LaporanKerusakanModel): Result<LaporanKerusakanModel> = request {
        val response = SupabaseClient.laporanKerusakanService.insertLaporanKerusakan(
            authHeader = authHeader(token),
            laporan = laporan
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("POST /rest/v1/laporan_kerusakan", response)
        }
        response.body()?.firstOrNull() ?: error("Supabase tidak mengembalikan data laporan kerusakan")
    }

    suspend fun updateLaporanKerusakan(token: String?, id: Long, laporan: LaporanKerusakanModel): Result<LaporanKerusakanModel> = request {
        val response = SupabaseClient.laporanKerusakanService.updateLaporanKerusakan(
            authHeader = authHeader(token),
            idFilter = "eq.$id",
            laporan = laporan
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("PATCH /rest/v1/laporan_kerusakan", response)
        }
        response.body()?.firstOrNull() ?: error("Laporan kerusakan $id tidak ditemukan saat diperbarui")
    }

    suspend fun deleteLaporanKerusakan(token: String?, id: Long): Result<Boolean> = request {
        val response = SupabaseClient.laporanKerusakanService.deleteLaporanKerusakan(
            authHeader = authHeader(token),
            idFilter = "eq.$id"
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("DELETE /rest/v1/laporan_kerusakan", response)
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
