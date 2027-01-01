package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class CloudflareApiClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    suspend fun healthCheck(rawBaseUrl: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            require(baseUrl.isNotEmpty()) { "URL del servidor vacía." }
            val request = Request.Builder()
                .url("$baseUrl/health")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("Servidor respondió HTTP ${response.code}")
                val body = JSONObject(response.body?.string().orEmpty())
                body.optBoolean("ok", false)
            }
        }
    }

    suspend fun registerAccount(
        rawBaseUrl: String,
        username: String,
        password: String,
        confirmPassword: String,
        phoneNumber: String,
        androidId: String,
        displayName: String,
        description: String,
        avatarKey: String
    ): Result<AuthRemoteResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            require(baseUrl.isNotEmpty()) { "Configura primero la URL del servidor." }
            val payload = JSONObject().apply {
                put("username", username.trim().lowercase())
                put("password", password)
                put("confirmPassword", confirmPassword)
                put("phoneNumber", phoneNumber.trim())
                put("androidId", androidId)
                put("displayName", displayName.trim())
                put("description", description.trim())
                put("avatarKey", avatarKey)
            }
            val request = Request.Builder()
                .url("$baseUrl/api/auth/register")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                parseAuthResponse(response)
            }
        }
    }

    suspend fun loginAccount(
        rawBaseUrl: String,
        username: String,
        password: String,
        androidId: String
    ): Result<AuthRemoteResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            require(baseUrl.isNotEmpty()) { "Configura primero la URL del servidor." }
            val payload = JSONObject().apply {
                put("username", username.trim().lowercase())
                put("password", password)
                put("androidId", androidId)
            }
            val request = Request.Builder()
                .url("$baseUrl/api/auth/login")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                parseAuthResponse(response)
            }
        }
    }

    suspend fun verifySession(
        rawBaseUrl: String,
        token: String,
        androidId: String
    ): Result<AuthRemoteResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val request = Request.Builder()
                .url("$baseUrl/api/auth/session")
                .header("Authorization", "Bearer $token")
                .header("X-Device-Id", androidId)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throwIfSessionReplaced(response.code, raw)
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "Sesión expirada (${response.code})")
                }
                val userObj = JSONObject(raw).optJSONObject("user") ?: JSONObject()
                AuthRemoteResult(
                    token = token,
                    username = userObj.optString("username"),
                    phoneRaw = userObj.optString("phoneRaw"),
                    displayName = userObj.optString("displayName"),
                    description = userObj.optString("description"),
                    avatarKey = userObj.optString("avatarKey", "person")
                )
            }
        }
    }

    suspend fun logout(
        rawBaseUrl: String,
        token: String,
        androidId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val request = Request.Builder()
                .url("$baseUrl/api/auth/logout")
                .header("Authorization", "Bearer $token")
                .header("X-Device-Id", androidId)
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { /* ignore status */ }
        }
    }

    suspend fun syncChannel(
        rawBaseUrl: String,
        token: String,
        androidId: String,
        channelId: String,
        code: String,
        name: String,
        description: String,
        iconKey: String,
        isPrivate: Boolean,
        isDirect: Boolean,
        memberPhones: List<String>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val payload = JSONObject().apply {
                put("id", channelId)
                put("code", code)
                put("name", name)
                put("description", description)
                put("iconKey", iconKey)
                put("isPrivate", isPrivate)
                put("isDirect", isDirect)
                put("memberPhones", JSONArray(memberPhones))
            }
            val request = Request.Builder()
                .url("$baseUrl/api/channels")
                .header("Authorization", "Bearer $token")
                .header("X-Device-Id", androidId)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val raw = response.body?.string().orEmpty()
                    throwIfSessionReplaced(response.code, raw)
                    error("No se pudo sincronizar el canal (${response.code})")
                }
            }
        }
    }

    suspend fun uploadMediaFile(
        rawBaseUrl: String,
        token: String,
        androidId: String,
        file: File,
        displayName: String,
        mimeType: String
    ): Result<UploadedMediaResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (mimeType.startsWith("video/", ignoreCase = true) && file.length() > CloudflareConfig.MAX_VIDEO_BYTES) {
                error("Los videos no pueden superar los 5 MB.")
            }
            if (file.length() > CloudflareConfig.MAX_FILE_BYTES) {
                error("El archivo supera el límite máximo permitido.")
            }
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val safeName = displayName.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(120)
            val requestBody = file.asRequestBody(mimeType.toMediaTypeOrNull())
            val request = Request.Builder()
                .url("$baseUrl/api/media/upload")
                .header("Authorization", "Bearer $token")
                .header("X-Device-Id", androidId)
                .header("X-Media-Name", safeName)
                .header("X-Media-Mime", mimeType)
                .post(requestBody)
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throwIfSessionReplaced(response.code, raw)
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "Error al subir archivo (${response.code})")
                }
                val json = JSONObject(raw)
                UploadedMediaResult(
                    mediaKey = json.getString("mediaKey"),
                    sizeBytes = json.optLong("sizeBytes", file.length()),
                    mimeType = json.optString("mimeType", mimeType),
                    fileName = json.optString("fileName", safeName),
                    expiresAt = json.optLong("expiresAt", 0L)
                )
            }
        }
    }

    suspend fun sendMessage(
        rawBaseUrl: String,
        token: String,
        androidId: String,
        channelId: String,
        type: String,
        textContent: String,
        mediaKey: String? = null,
        mediaName: String? = null,
        mediaMime: String? = null,
        mediaSize: Long = 0L,
        audioDurationMs: Long = 0L
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val payload = JSONObject().apply {
                put("channelId", channelId)
                put("type", type)
                put("textContent", textContent)
                if (!mediaKey.isNullOrBlank()) {
                    put("mediaKey", mediaKey)
                    put("mediaName", mediaName ?: "archivo")
                    put("mediaMime", mediaMime ?: "application/octet-stream")
                    put("mediaSize", mediaSize)
                }
                put("audioDurationMs", audioDurationMs)
            }
            val request = Request.Builder()
                .url("$baseUrl/api/messages")
                .header("Authorization", "Bearer $token")
                .header("X-Device-Id", androidId)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val raw = response.body?.string().orEmpty()
                    throwIfSessionReplaced(response.code, raw)
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo enviar (${response.code})")
                }
            }
        }
    }

    suspend fun fetchPendingMessages(
        rawBaseUrl: String,
        token: String,
        androidId: String
    ): Result<List<RemotePendingMessage>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val request = Request.Builder()
                .url("$baseUrl/api/messages/pending")
                .header("Authorization", "Bearer $token")
                .header("X-Device-Id", androidId)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throwIfSessionReplaced(response.code, raw)
                    error("Error consultando pendientes (${response.code})")
                }
                val root = JSONObject(raw)
                val arr = root.optJSONArray("messages") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            RemotePendingMessage(
                                id = obj.getString("id"),
                                channelId = obj.getString("channelId"),
                                senderPhone = obj.optString("senderPhone"),
                                senderName = obj.optString("senderName"),
                                type = obj.optString("type", "TEXT"),
                                textContent = obj.optString("textContent"),
                                mediaKey = obj.optString("mediaKey").takeIf { it.isNotBlank() && it != "null" },
                                mediaName = obj.optString("mediaName").takeIf { it.isNotBlank() && it != "null" },
                                mediaMime = obj.optString("mediaMime").takeIf { it.isNotBlank() && it != "null" },
                                mediaSize = obj.optLong("mediaSize", 0L),
                                audioDurationMs = obj.optLong("audioDurationMs", 0L),
                                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                                expiresAt = obj.optLong("expiresAt", 0L)
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun downloadMediaToFile(
        rawBaseUrl: String,
        token: String,
        androidId: String,
        mediaKey: String,
        destFile: File
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val request = Request.Builder()
                .url("$baseUrl/api/media/$mediaKey")
                .header("Authorization", "Bearer $token")
                .header("X-Device-Id", androidId)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val raw = response.body?.string().orEmpty()
                    throwIfSessionReplaced(response.code, raw)
                    error("Archivo no disponible (${response.code})")
                }
                val body = response.body ?: error("Respuesta vacía")
                destFile.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                destFile
            }
        }
    }

    suspend fun acknowledgeMessageDelivered(
        rawBaseUrl: String,
        token: String,
        androidId: String,
        messageId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val encodedId = URLEncoder.encode(messageId, "UTF-8")
            val request = Request.Builder()
                .url("$baseUrl/api/messages/$encodedId/ack")
                .header("Authorization", "Bearer $token")
                .header("X-Device-Id", androidId)
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val raw = response.body?.string().orEmpty()
                    throwIfSessionReplaced(response.code, raw)
                    error("ACK falló (${response.code})")
                }
            }
        }
    }

    /**
     * Broadcasts a lightweight real-time toque signal (only "toque_accepted" or "toque_cancel").
     * Declining a toque is intentionally never sent to the server or sender.
     */
    suspend fun sendToqueSignal(
        rawBaseUrl: String,
        token: String,
        androidId: String,
        channelId: String,
        toqueId: String,
        event: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val payload = JSONObject().apply {
                put("channelId", channelId)
                put("id", toqueId)
                put("event", event)
            }
            val request = Request.Builder()
                .url("$baseUrl/api/toque/signal")
                .header("Authorization", "Bearer $token")
                .header("X-Device-Id", androidId)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val raw = response.body?.string().orEmpty()
                    throwIfSessionReplaced(response.code, raw)
                }
            }
        }
    }

    fun openChannelWebSocket(
        rawBaseUrl: String,
        token: String,
        androidId: String,
        channelId: String,
        onTextMessage: (String) -> Unit,
        onClosed: () -> Unit
    ): WebSocket {
        val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
        val wsUrl = CloudflareConfig.toWebSocketUrl(baseUrl, channelId, token, androidId)
        val request = Request.Builder().url(wsUrl).build()
        return client.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, text: String) {
                    onTextMessage(text)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    onClosed()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    onClosed()
                }
            }
        )
    }

    suspend fun lookupUserByPhone(
        rawBaseUrl: String,
        token: String,
        androidId: String,
        rawPhone: String
    ): Result<RemoteUserLookup?> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val cleanedPhone = rawPhone.trim().replace(Regex("[^+0-9]"), "")
            require(cleanedPhone.replace(Regex("\\D"), "").length >= 6) {
                "Número de teléfono inválido."
            }
            val encodedPhone = URLEncoder.encode(cleanedPhone, "UTF-8")
            val request = Request.Builder()
                .url("$baseUrl/api/users/$encodedPhone")
                .header("Authorization", "Bearer $token")
                .header("X-Device-Id", androidId)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                throwIfSessionReplaced(response.code, raw)
                if (response.code == 404) return@runCatching null
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "Error al buscar usuario (${response.code})")
                }
                val userObj = JSONObject(raw).optJSONObject("user") ?: return@runCatching null
                RemoteUserLookup(
                    phoneNormalized = userObj.optString("phoneNormalized"),
                    phoneRaw = userObj.optString("phoneRaw"),
                    username = userObj.optString("username"),
                    displayName = userObj.optString("displayName"),
                    description = userObj.optString("description"),
                    avatarKey = userObj.optString("avatarKey", "person")
                )
            }
        }
    }

    private fun parseAuthResponse(response: Response): AuthRemoteResult {
        val raw = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
            val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
            error(msg?.takeIf { it.isNotBlank() } ?: "Error de autenticación (${response.code})")
        }
        val json = JSONObject(raw)
        val userObj = json.optJSONObject("user") ?: JSONObject()
        return AuthRemoteResult(
            token = json.getString("token"),
            username = userObj.optString("username"),
            phoneRaw = userObj.optString("phoneRaw"),
            displayName = userObj.optString("displayName"),
            description = userObj.optString("description"),
            avatarKey = userObj.optString("avatarKey", "person"),
            replacedOtherDevice = json.optBoolean("replacedOtherDevice", false)
        )
    }

    private fun throwIfSessionReplaced(statusCode: Int, rawBody: String) {
        if (statusCode == 401) {
            val code = runCatching { JSONObject(rawBody).optString("code") }.getOrNull()
            if (code == "SESSION_REPLACED") {
                val msg = runCatching { JSONObject(rawBody).optString("error") }.getOrNull()
                throw SessionReplacedException(
                    msg?.takeIf { it.isNotBlank() }
                        ?: "Se inició sesión en otro dispositivo. Se cerró tu sesión aquí."
                )
            }
        }
    }
}
