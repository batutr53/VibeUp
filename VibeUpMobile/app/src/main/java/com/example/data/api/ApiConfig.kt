package com.example.data.api

import com.example.BuildConfig

object ApiConfig {
    val BASE_URL: String
        get() {
            val value = BuildConfig.API_BASE_URL.trim()
            return if (value.endsWith("/")) value else "$value/"
        }

    val CHAT_HUB_URL: String
        get() = BASE_URL.trimEnd('/') + "/hubs/chat"

    fun resolveMediaUrl(url: String?): String {
        val value = url?.trim().orEmpty()
        if (value.isBlank()) return ""
        if (
            value.startsWith("http://", ignoreCase = true) ||
            value.startsWith("https://", ignoreCase = true) ||
            value.startsWith("content://", ignoreCase = true) ||
            value.startsWith("file://", ignoreCase = true) ||
            value.startsWith("data:", ignoreCase = true)
        ) {
            return value
        }
        if (value.startsWith("seed://", ignoreCase = true) || value.startsWith("legacy://", ignoreCase = true)) {
            return ""
        }
        val base = BASE_URL.trimEnd('/')
        val path = if (value.startsWith("/")) value else "/$value"
        return base + path
    }

    fun resolveNullableMediaUrl(url: String?): String? =
        resolveMediaUrl(url).ifBlank { null }
}
