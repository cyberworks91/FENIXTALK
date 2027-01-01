package com.example.data.remote

import java.net.URLEncoder

object CloudflareConfig {
    /**
     * Único servidor Cloudflare de FenixTalk para toda la aplicación.
     */
    const val SERVER_URL: String = "https://fenixtalk-server.tu-sitio.workers.dev"

    const val MAX_VIDEO_BYTES: Long = 5L * 1024L * 1024L // 5 MB hard limit for videos
    const val MAX_FILE_BYTES: Long = 15L * 1024L * 1024L // 15 MB limit for other files
    const val PENDING_TTL_DAYS: Int = 3

    fun isConfigured(): Boolean {
        val url = normalizeBaseUrl(SERVER_URL)
        return url.isNotBlank() &&
            !url.contains("tu-subdominio", ignoreCase = true) &&
            !url.contains("tu-usuario", ignoreCase = true)
    }

    fun activeBaseUrl(): String = if (isConfigured()) normalizeBaseUrl(SERVER_URL) else ""

    fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun toWebSocketUrl(
        baseUrl: String,
        channelId: String,
        token: String,
        deviceId: String = ""
    ): String {
        val wsBase = when {
            baseUrl.startsWith("https://", ignoreCase = true) -> "wss://" + baseUrl.substring(8)
            baseUrl.startsWith("http://", ignoreCase = true) -> "ws://" + baseUrl.substring(7)
            else -> "wss://$baseUrl"
        }
        val encodedChannel = URLEncoder.encode(channelId, "UTF-8")
        val encodedToken = URLEncoder.encode(token, "UTF-8")
        val deviceParam = if (deviceId.isNotBlank()) {
            "&deviceId=${URLEncoder.encode(deviceId, "UTF-8")}"
        } else {
            ""
        }
        return "$wsBase/ws/channel/$encodedChannel?token=$encodedToken$deviceParam"
    }
}

class SessionReplacedException(
    message: String = "Se inició sesión en otro dispositivo. Se cerró tu sesión aquí."
) : Exception(message)

enum class ServerConnectionStatus(val label: String) {
    UNCONFIGURED("Pendiente"),
    CONNECTING("Conectando…"),
    CONNECTED("Conectado"),
    ERROR("Sin conexión")
}

data class AuthRemoteResult(
    val token: String,
    val username: String,
    val phoneRaw: String,
    val displayName: String,
    val description: String,
    val avatarKey: String,
    val replacedOtherDevice: Boolean = false
)

data class RemotePendingMessage(
    val id: String,
    val channelId: String,
    val senderPhone: String,
    val senderName: String,
    val type: String,
    val textContent: String,
    val mediaKey: String?,
    val mediaName: String?,
    val mediaMime: String?,
    val mediaSize: Long,
    val audioDurationMs: Long,
    val createdAt: Long,
    val expiresAt: Long
)

data class UploadedMediaResult(
    val mediaKey: String,
    val sizeBytes: Long,
    val mimeType: String,
    val fileName: String,
    val expiresAt: Long
)

data class RemoteUserLookup(
    val phoneNormalized: String,
    val phoneRaw: String,
    val username: String,
    val displayName: String,
    val description: String,
    val avatarKey: String
)
