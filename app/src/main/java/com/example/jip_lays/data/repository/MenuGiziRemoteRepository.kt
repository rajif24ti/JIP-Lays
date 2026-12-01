package com.example.jip_lays.data.repository

import com.example.jip_lays.data.model.MenuGiziModel
import com.example.jip_lays.data.network.SupabaseClient
import com.example.jip_lays.data.network.SupabaseConfig
import com.example.jip_lays.data.network.SupabaseErrorHandler
import com.example.jip_lays.data.network.SupabaseSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MenuGiziRemoteRepository {

    suspend fun getMenuGizi(token: String?, produksiId: Long? = null): Result<List<MenuGiziModel>> = request {
        val filterId = produksiId?.let { "eq.$it" }
        val response = SupabaseClient.menuGiziService.getMenuGizi(
            authHeader = authHeader(token),
            filterProduksiId = filterId
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("GET /rest/v1/menu_gizi", response)
        }
        response.body() ?: error("Respons data menu gizi kosong")
    }

    suspend fun insertMenuGizi(token: String?, menuGizi: MenuGiziModel): Result<MenuGiziModel> = request {
        val response = SupabaseClient.menuGiziService.insertMenuGizi(
            authHeader = authHeader(token),
            menuGizi = menuGizi
        )
        if (!response.isSuccessful) {
            SupabaseErrorHandler.handleUnsuccessfulResponse("POST /rest/v1/menu_gizi", response)
        }
        response.body()?.firstOrNull() ?: error("Supabase tidak mengembalikan data menu gizi")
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
