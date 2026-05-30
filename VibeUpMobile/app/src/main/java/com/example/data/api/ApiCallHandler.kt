package com.example.data.api

import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

object ApiCallHandler {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private class ApiErrorResponse(
        val success: Boolean,
        val message: String?,
        val errors: List<String>? = null
    )

    fun parseException(throwable: Throwable): String {
        android.util.Log.e("VibeUpApi", "API Request exception occurred:", throwable)
        return when (throwable) {
            is SocketTimeoutException -> {
                "İstek zaman aşımına uğradı. Lütfen tekrar dene. (Zaman Aşımı)"
            }
            is IOException -> {
                "Sunucuya ulaşılamadı (${ApiConfig.BASE_URL}). Telefon ve bilgisayar aynı Wi-Fi ağında olmalı. API'nin çalıştığından emin ol. (${throwable.localizedMessage ?: throwable.javaClass.simpleName})"
            }
            is HttpException -> {
                val code = throwable.code()
                android.util.Log.e("VibeUpApi", "HttpException code = $code")
                
                // Try parsing the error body for EVERY status code to extract maximum details
                var detailedError: String? = null
                var rawBody: String? = null
                try {
                    val bodyString = throwable.response()?.errorBody()?.string()
                    rawBody = bodyString
                    android.util.Log.e("VibeUpApi", "Network Error Body (Code $code): $bodyString")
                    
                    if (!bodyString.isNullOrBlank()) {
                        val adapter = moshi.adapter(ApiErrorResponse::class.java)
                        val response = adapter.fromJson(bodyString)
                        val errorsList = response?.errors
                        val errMsg = response?.message
                        
                        detailedError = if (!errorsList.isNullOrEmpty()) {
                            errorsList.joinToString("\n")
                        } else if (!errMsg.isNullOrBlank()) {
                            errMsg
                        } else {
                            null
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("VibeUpApi", "Failed to parse error response body for code $code", e)
                }

                if (detailedError != null) {
                    "$detailedError (Kod: $code)"
                } else {
                    val defaultMsg = when (code) {
                        400 -> "Geçersiz istek. Lütfen alanları kontrol et."
                        401 -> "Oturum süren doldu veya geçersiz kimlik bilgisi."
                        403 -> "Bu işlem için yetkin yok."
                        404 -> "Kayıt bulunamadı veya adres geçersiz."
                        500 -> "Sunucu iç hatası oluştu."
                        else -> "Bilinmeyen sunucu hatası."
                    }
                    if (!rawBody.isNullOrBlank()) {
                        // If it's HTML or some other raw text, show at least first 150 characters
                        val snippet = if (rawBody.length > 150) rawBody.take(150) + "..." else rawBody
                        "$defaultMsg (Kod: $code)\nDetay: $snippet"
                    } else {
                        "$defaultMsg (Kod: $code)"
                    }
                }
            }
            is JsonDataException -> {
                "Sunucudan gelen veri okunamadı. Uygulamayı güncelleyip tekrar deneyin."
            }
            else -> {
                val raw = throwable.message.orEmpty()
                if (raw.contains("Expected ", ignoreCase = true) && raw.contains(" at path ", ignoreCase = true)) {
                    "Sunucudan gelen veri okunamadı. Uygulamayı güncelleyip tekrar deneyin."
                } else {
                    raw.ifBlank { "İşlem sırasında beklenmeyen bir hata oluştu. (${throwable.javaClass.simpleName})" }
                }
            }
        }
    }
}
