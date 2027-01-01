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

    suspend fun fetchAdminBootstrapStatus(rawBaseUrl: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
                require(baseUrl.isNotEmpty()) { "Servidor no configurado." }
                val request = Request.Builder()
                    .url("$baseUrl/api/admin/status")
                    .get()
                    .build()
                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                        error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo consultar el estado admin (${response.code})")
                    }
                    JSONObject(raw).optBoolean("hasServerAdmins", false)
                }
            }
        }

    suspend fun adminLogin(
        rawBaseUrl: String,
        username: String,
        password: String
    ): Result<AdminAuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            require(baseUrl.isNotEmpty()) { "Servidor no configurado." }
            val payload = JSONObject().apply {
                put("username", username.trim().lowercase())
                put("password", password)
            }
            val request = Request.Builder()
                .url("$baseUrl/api/admin/login")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "Credenciales de administrador incorrectas.")
                }
                val json = JSONObject(raw)
                val adminObj = json.optJSONObject("admin") ?: JSONObject()
                AdminAuthResult(
                    token = json.getString("token"),
                    admin = AdminAccountSummary(
                        username = adminObj.optString("username"),
                        displayName = adminObj.optString("displayName"),
                        phoneRaw = adminObj.optString("phoneRaw"),
                        createdAt = adminObj.optLong("createdAt", 0L)
                    ),
                    hasServerAdmins = json.optBoolean("hasServerAdmins", true)
                )
            }
        }
    }

    suspend fun registerServerAdmin(
        rawBaseUrl: String,
        adminToken: String?,
        username: String,
        password: String,
        confirmPassword: String,
        displayName: String,
        phoneNumber: String
    ): Result<AdminRegisterResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            require(baseUrl.isNotEmpty()) { "Servidor no configurado." }
            val payload = JSONObject().apply {
                put("username", username.trim().lowercase())
                put("password", password)
                put("confirmPassword", confirmPassword)
                put("displayName", displayName.trim())
                put("phoneNumber", phoneNumber.trim())
            }
            val requestBuilder = Request.Builder()
                .url("$baseUrl/api/admin/register-admin")
                .post(payload.toString().toRequestBody(jsonMediaType))
            if (!adminToken.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $adminToken")
            }
            client.newCall(requestBuilder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo registrar el administrador (${response.code})")
                }
                val json = JSONObject(raw)
                val adminObj = json.optJSONObject("admin") ?: JSONObject()
                AdminRegisterResult(
                    bootstrappedFirstAdmin = json.optBoolean("bootstrappedFirstAdmin", false),
                    token = json.optString("token").takeIf { it.isNotBlank() && it != "null" },
                    admin = AdminAccountSummary(
                        username = adminObj.optString("username"),
                        displayName = adminObj.optString("displayName"),
                        phoneRaw = adminObj.optString("phoneRaw"),
                        createdAt = adminObj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    suspend fun listServerAdmins(
        rawBaseUrl: String,
        adminToken: String
    ): Result<List<AdminAccountSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            require(baseUrl.isNotEmpty()) { "Servidor no configurado." }
            val request = Request.Builder()
                .url("$baseUrl/api/admin/list")
                .header("Authorization", "Bearer $adminToken")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo cargar la lista de administradores (${response.code})")
                }
                val arr = JSONObject(raw).optJSONArray("admins") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            AdminAccountSummary(
                                username = obj.optString("username"),
                                displayName = obj.optString("displayName"),
                                phoneRaw = obj.optString("phoneRaw"),
                                createdAt = obj.optLong("createdAt", 0L)
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun fetchAdminOverview(
        rawBaseUrl: String,
        adminToken: String
    ): Result<AdminOverview> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val request = Request.Builder()
                .url("$baseUrl/api/admin/overview")
                .header("Authorization", "Bearer $adminToken")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo obtener el estado del servidor (${response.code})")
                }
                val json = JSONObject(raw)
                val storage = json.optJSONObject("storage") ?: JSONObject()
                val counts = json.optJSONObject("counts") ?: JSONObject()
                AdminOverview(
                    dbStatus = json.optString("dbStatus", "online"),
                    schemaVersion = json.optInt("schemaVersion", 4),
                    mediaStorage = json.optString("mediaStorage", "d1"),
                    serverTime = json.optLong("serverTime", System.currentTimeMillis()),
                    quotaBytes = storage.optLong("quotaBytes", 5L * 1024L * 1024L * 1024L),
                    usedBytes = storage.optLong("usedBytes", 0L),
                    mediaBytes = storage.optLong("mediaBytes", 0L),
                    mediaCount = storage.optInt("mediaCount", 0),
                    mediaChunks = storage.optInt("mediaChunks", 0),
                    toneBytes = storage.optLong("toneBytes", 0L),
                    toneCount = storage.optInt("toneCount", 0),
                    toneChunks = storage.optInt("toneChunks", 0),
                    usersCount = counts.optInt("users", 0),
                    blockedUsersCount = counts.optInt("blockedUsers", 0),
                    adminsCount = counts.optInt("admins", 0),
                    channelsCount = counts.optInt("channels", 0),
                    blockedChannelsCount = counts.optInt("blockedChannels", 0),
                    pendingMessagesCount = counts.optInt("pendingMessages", 0),
                    stickerPacksCount = counts.optInt("stickerPacks", 0)
                )
            }
        }
    }

    suspend fun fetchAdminUsers(
        rawBaseUrl: String,
        adminToken: String
    ): Result<List<AdminUserRecord>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val request = Request.Builder()
                .url("$baseUrl/api/admin/users")
                .header("Authorization", "Bearer $adminToken")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudieron cargar los usuarios (${response.code})")
                }
                val arr = JSONObject(raw).optJSONArray("users") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            AdminUserRecord(
                                phoneNormalized = obj.optString("phoneNormalized"),
                                phoneRaw = obj.optString("phoneRaw"),
                                username = obj.optString("username"),
                                displayName = obj.optString("displayName"),
                                description = obj.optString("description"),
                                avatarKey = obj.optString("avatarKey", "person"),
                                isAppAdmin = obj.optBoolean("isAppAdmin", false),
                                isBlocked = obj.optBoolean("isBlocked", false),
                                createdAt = obj.optLong("createdAt", 0L),
                                updatedAt = obj.optLong("updatedAt", 0L)
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun createAdminUser(
        rawBaseUrl: String,
        adminToken: String,
        username: String,
        password: String,
        displayName: String,
        phoneNumber: String,
        description: String,
        isAppAdmin: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val payload = JSONObject().apply {
                put("username", username.trim().lowercase())
                put("password", password)
                put("displayName", displayName.trim())
                put("phoneNumber", phoneNumber.trim())
                put("description", description.trim())
                put("isAppAdmin", isAppAdmin)
            }
            val request = Request.Builder()
                .url("$baseUrl/api/admin/users")
                .header("Authorization", "Bearer $adminToken")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo crear el usuario (${response.code})")
                }
            }
        }
    }

    suspend fun updateAdminUser(
        rawBaseUrl: String,
        adminToken: String,
        targetUsername: String,
        displayName: String? = null,
        phoneNumber: String? = null,
        description: String? = null,
        newPassword: String? = null,
        isAppAdmin: Boolean? = null,
        isBlocked: Boolean? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val encoded = URLEncoder.encode(targetUsername.trim().lowercase(), "UTF-8")
            val payload = JSONObject().apply {
                if (displayName != null) put("displayName", displayName.trim())
                if (phoneNumber != null) put("phoneNumber", phoneNumber.trim())
                if (description != null) put("description", description.trim())
                if (!newPassword.isNullOrEmpty()) put("password", newPassword)
                if (isAppAdmin != null) put("isAppAdmin", isAppAdmin)
                if (isBlocked != null) put("isBlocked", isBlocked)
            }
            val request = Request.Builder()
                .url("$baseUrl/api/admin/users/$encoded")
                .header("Authorization", "Bearer $adminToken")
                .put(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo actualizar el usuario (${response.code})")
                }
            }
        }
    }

    suspend fun deleteAdminUser(
        rawBaseUrl: String,
        adminToken: String,
        targetUsername: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val encoded = URLEncoder.encode(targetUsername.trim().lowercase(), "UTF-8")
            val request = Request.Builder()
                .url("$baseUrl/api/admin/users/$encoded")
                .header("Authorization", "Bearer $adminToken")
                .delete()
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo eliminar el usuario (${response.code})")
                }
            }
        }
    }

    suspend fun fetchAdminChannels(
        rawBaseUrl: String,
        adminToken: String
    ): Result<List<AdminChannelRecord>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val request = Request.Builder()
                .url("$baseUrl/api/admin/channels")
                .header("Authorization", "Bearer $adminToken")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudieron cargar los canales (${response.code})")
                }
                val arr = JSONObject(raw).optJSONArray("channels") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            AdminChannelRecord(
                                id = obj.optString("id"),
                                code = obj.optString("code"),
                                name = obj.optString("name"),
                                description = obj.optString("description"),
                                iconKey = obj.optString("iconKey", "public"),
                                isPrivate = obj.optBoolean("isPrivate", false),
                                isDirect = obj.optBoolean("isDirect", false),
                                isBlocked = obj.optBoolean("isBlocked", false),
                                hasPin = obj.optBoolean("hasPin", false),
                                createdBy = obj.optString("createdBy"),
                                createdAt = obj.optLong("createdAt", 0L),
                                memberCount = obj.optInt("memberCount", 0)
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun updateAdminChannel(
        rawBaseUrl: String,
        adminToken: String,
        channelId: String,
        name: String? = null,
        description: String? = null,
        isPrivate: Boolean? = null,
        isBlocked: Boolean? = null,
        pinCode: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val encoded = URLEncoder.encode(channelId, "UTF-8")
            val payload = JSONObject().apply {
                if (name != null) put("name", name.trim())
                if (description != null) put("description", description.trim())
                if (isPrivate != null) put("isPrivate", isPrivate)
                if (isBlocked != null) put("isBlocked", isBlocked)
                if (pinCode != null) put("pinCode", pinCode.trim())
            }
            val request = Request.Builder()
                .url("$baseUrl/api/admin/channels/$encoded")
                .header("Authorization", "Bearer $adminToken")
                .put(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo actualizar el canal (${response.code})")
                }
            }
        }
    }

    suspend fun deleteAdminChannel(
        rawBaseUrl: String,
        adminToken: String,
        channelId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val encoded = URLEncoder.encode(channelId, "UTF-8")
            val request = Request.Builder()
                .url("$baseUrl/api/admin/channels/$encoded")
                .header("Authorization", "Bearer $adminToken")
                .delete()
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo eliminar el canal (${response.code})")
                }
            }
        }
    }

    suspend fun fetchServerTones(rawBaseUrl: String): Result<List<ServerToneItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
                val request = Request.Builder()
                    .url("$baseUrl/api/tones")
                    .get()
                    .build()
                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        error("No se pudieron cargar los tonos (${response.code})")
                    }
                    val arr = JSONObject(raw).optJSONArray("tones") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            add(
                                ServerToneItem(
                                    id = obj.optString("id"),
                                    name = obj.optString("name"),
                                    fileName = obj.optString("fileName"),
                                    mimeType = obj.optString("mimeType", "audio/mpeg"),
                                    sizeBytes = obj.optLong("sizeBytes", 0L),
                                    uploadedBy = obj.optString("uploadedBy"),
                                    createdAt = obj.optLong("createdAt", 0L)
                                )
                            )
                        }
                    }
                }
            }
        }

    suspend fun uploadServerTone(
        rawBaseUrl: String,
        adminToken: String,
        toneName: String,
        file: File,
        fileName: String,
        mimeType: String
    ): Result<ServerToneItem> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(100)
            val request = Request.Builder()
                .url("$baseUrl/api/admin/tones")
                .header("Authorization", "Bearer $adminToken")
                .header("X-Tone-Name", toneName.trim().take(60))
                .header("X-Media-Name", safeName)
                .header("X-Media-Mime", mimeType)
                .post(file.asRequestBody(mimeType.toMediaTypeOrNull()))
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo subir el tono (${response.code})")
                }
                val obj = JSONObject(raw).optJSONObject("tone") ?: JSONObject()
                ServerToneItem(
                    id = obj.optString("id"),
                    name = obj.optString("name", toneName),
                    fileName = obj.optString("fileName", safeName),
                    mimeType = obj.optString("mimeType", mimeType),
                    sizeBytes = obj.optLong("sizeBytes", file.length()),
                    uploadedBy = obj.optString("uploadedBy"),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }
    }

    suspend fun deleteServerTone(
        rawBaseUrl: String,
        adminToken: String,
        toneId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val encoded = URLEncoder.encode(toneId, "UTF-8")
            val request = Request.Builder()
                .url("$baseUrl/api/admin/tones/$encoded")
                .header("Authorization", "Bearer $adminToken")
                .delete()
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "No se pudo eliminar el tono (${response.code})")
                }
            }
        }
    }

    suspend fun downloadServerToneToFile(
        rawBaseUrl: String,
        toneId: String,
        destFile: File
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
            val encoded = URLEncoder.encode(toneId, "UTF-8")
            val request = Request.Builder()
                .url("$baseUrl/api/tones/$encoded/audio")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("No se pudo descargar el tono (${response.code})")
                }
                val body = response.body ?: error("Respuesta vacía")
                destFile.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                }
                destFile
            }
        }
    }

    suspend fun fetchStickerPacks(rawBaseUrl: String): Result<List<RemoteStickerPack>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = CloudflareConfig.normalizeBaseUrl(rawBaseUrl)
                val request = Request.Builder()
                    .url("$baseUrl/api/sticker-packs")
                    .get()
                    .build()
                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        error("No se pudieron cargar los paquetes de stickers (${response.code})")
                    }
                    val arr = JSONObject(raw).optJSONArray("packs") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val p = arr.getJSONObject(i)
                            val itemsArr = p.optJSONArray("items") ?: JSONArray()
                            val items = buildList {
                                for (j in 0 until itemsArr.length()) {
                                    val it = itemsArr.getJSONObject(j)
                                    add(
                                        RemoteStickerItem(
                                            id = it.optString("id"),
                                            emoji = it.optString("emoji"),
                                            label = it.optString("label")
                                        )
                                    )
                                }
                            }
                            add(
                                RemoteStickerPack(
                                    id = p.optString("id"),
                                    name = p.optString("name"),
                                    description = p.optString("description"),
                                    category = p.optString("category"),
                                    previewEmoji = p.optString("previewEmoji", "✨"),
                                    items = items
                                )
                            )
                        }
                    }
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
