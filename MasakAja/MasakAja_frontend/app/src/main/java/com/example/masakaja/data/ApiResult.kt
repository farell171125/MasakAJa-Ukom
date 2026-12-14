package com.example.masakaja.data

import com.example.masakaja.data.dto.ErrorResponse
import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()

    data class Error(
        val message: String,
        val fieldErrors: Map<String, String> = emptyMap(),
        val code: Int? = null
    ) : ApiResult<Nothing>()
}

private val gson = Gson()

suspend fun <T> apiCall(block: suspend () -> T): ApiResult<T> {
    return try {
        ApiResult.Success(block())
    } catch (e: HttpException) {
        val code = e.code()
        if (code == 401) {
            runCatching { UserRepository.clearSession() }
            AuthEvents.notifyUnauthorized()
        }
        val body = e.response()?.errorBody()?.string()
        val parsed = runCatching { gson.fromJson(body, ErrorResponse::class.java) }.getOrNull()
        val fieldErrors = parsed?.errors
            ?.mapValues { (_, messages) -> messages.firstOrNull().orEmpty() }
            .orEmpty()
        val message = fieldErrors.values.firstOrNull()
            ?: parsed?.message
            ?: when (e.code()) {
                401 -> "Sesi Anda berakhir. Silakan login kembali."
                403 -> "Akses ditolak."
                404 -> "Data tidak ditemukan."
                429 -> "Terlalu banyak percobaan. Coba lagi nanti."
                else -> "Terjadi kesalahan pada server."
            }
        ApiResult.Error(message, fieldErrors, code)
    } catch (e: IOException) {
        ApiResult.Error("Tidak dapat terhubung ke server. Periksa koneksi Anda.")
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Terjadi kesalahan tak terduga.")
    }
}
