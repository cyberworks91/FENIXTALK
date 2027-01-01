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

data class AdminAccountSummary(
    val username: String,
    val displayName: String,
    val phoneRaw: String,
    val createdAt: Long
)

data class AdminAuthResult(
    val token: String,
    val admin: AdminAccountSummary,
    val hasServerAdmins: Boolean
)

data class AdminRegisterResult(
    val bootstrappedFirstAdmin: Boolean,
    val token: String?,
    val admin: AdminAccountSummary
)

data class AdminOverview(
    val dbStatus: String,
    val schemaVersion: Int,
    val mediaStorage: String,
    val serverTime: Long,
    val quotaBytes: Long,
    val usedBytes: Long,
    val mediaBytes: Long,
    val mediaCount: Int,
    val mediaChunks: Int,
    val toneBytes: Long,
    val toneCount: Int,
    val toneChunks: Int,
    val usersCount: Int,
    val blockedUsersCount: Int,
    val adminsCount: Int,
    val channelsCount: Int,
    val blockedChannelsCount: Int,
    val pendingMessagesCount: Int,
    val stickerPacksCount: Int
)

data class AdminUserRecord(
    val phoneNormalized: String,
    val phoneRaw: String,
    val username: String,
    val displayName: String,
    val description: String,
    val avatarKey: String,
    val isAppAdmin: Boolean,
    val isBlocked: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

data class AdminChannelRecord(
    val id: String,
    val code: String,
    val name: String,
    val description: String,
    val iconKey: String,
    val isPrivate: Boolean,
    val isDirect: Boolean,
    val isBlocked: Boolean,
    val hasPin: Boolean,
    val createdBy: String,
    val createdAt: Long,
    val memberCount: Int
)

data class ServerToneItem(
    val id: String,
    val name: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val uploadedBy: String,
    val createdAt: Long
)

data class RemoteStickerItem(
    val id: String,
    val emoji: String,
    val label: String
)

data class RemoteStickerPack(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val previewEmoji: String,
    val items: List<RemoteStickerItem>
)
