package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object AppUpdateConfig {
    /**
     * Repositorio público de GitHub con formato "usuario/repositorio"
     * (ejemplo: "frandyj91/FenixTalk").
     */
    const val GITHUB_REPO: String = "cyberworks91/FENIXTALK"

    val releasesPageUrl: String
        get() = "https://github.com/$GITHUB_REPO/releases/latest"

    val latestApiUrl: String
        get() = "https://api.github.com/repos/$GITHUB_REPO/releases/latest"

    fun isConfigured(): Boolean {
        val parts = GITHUB_REPO.trim().split("/")
        return parts.size == 2 &&
            parts[0].isNotBlank() &&
            parts[1].isNotBlank() &&
            !GITHUB_REPO.contains("TU_USUARIO", ignoreCase = true) &&
            !GITHUB_REPO.contains("TU_REPO", ignoreCase = true)
    }
}

data class AppReleaseInfo(
    val versionName: String,
    val tagName: String,
    val title: String,
    val notes: String,
    val publishedAt: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val apkSizeBytes: Long
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String, val checkedAtMillis: Long) : UpdateCheckState
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckState
    data object NotConfigured : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

class AppUpdateChecker {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun checkLatestRelease(currentVersionName: String): UpdateCheckState =
        withContext(Dispatchers.IO) {
            if (!AppUpdateConfig.isConfigured()) {
                return@withContext UpdateCheckState.NotConfigured
            }

            runCatching {
                val request = Request.Builder()
                    .url(AppUpdateConfig.latestApiUrl)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "FenixTalk-Android")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    when (response.code) {
                        404 -> return@withContext UpdateCheckState.Error(
                            "Aún no hay versiones publicadas en GitHub Releases."
                        )
                        403 -> return@withContext UpdateCheckState.Error(
                            "Límite temporal de consultas de GitHub alcanzado. Intenta más tarde."
                        )
                    }
                    if (!response.isSuccessful) {
                        return@withContext UpdateCheckState.Error(
                            "No se pudo consultar actualizaciones (HTTP ${response.code})."
                        )
                    }

                    val body = JSONObject(response.body?.string().orEmpty())
                    val tagName = body.optString("tag_name").trim()
                    if (tagName.isEmpty()) {
                        return@withContext UpdateCheckState.Error(
                            "La respuesta de GitHub no contiene información de versión."
                        )
                    }

                    val htmlUrl = body.optString("html_url").trim()
                        .takeIf { it.startsWith("https://", ignoreCase = true) }
                        ?: AppUpdateConfig.releasesPageUrl

                    val assets = body.optJSONArray("assets")
                    var apkUrl: String? = null
                    var apkSize = 0L
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.optJSONObject(i) ?: continue
                            val assetName = asset.optString("name")
                            val candidateUrl = asset.optString("browser_download_url").trim()
                            if (assetName.endsWith(".apk", ignoreCase = true) &&
                                candidateUrl.startsWith("https://", ignoreCase = true)
                            ) {
                                apkUrl = candidateUrl
                                apkSize = asset.optLong("size", 0L)
                                break
                            }
                        }
                    }

                    val normalizedRemote = normalizeVersion(tagName)
                    val notes = body.optString("body").trim()
                    val title = body.optString("name").trim().ifEmpty { "FenixTalk $tagName" }
                    val publishedAt = body.optString("published_at").trim()

                    if (isRemoteVersionNewer(currentVersionName, normalizedRemote)) {
                        UpdateCheckState.UpdateAvailable(
                            AppReleaseInfo(
                                versionName = normalizedRemote,
                                tagName = tagName,
                                title = title,
                                notes = notes.ifBlank { "Mejoras generales y correcciones." },
                                publishedAt = publishedAt,
                                downloadUrl = apkUrl ?: htmlUrl,
                                releasePageUrl = htmlUrl,
                                apkSizeBytes = apkSize
                            )
                        )
                    } else {
                        UpdateCheckState.UpToDate(
                            currentVersion = normalizeVersion(currentVersionName),
                            checkedAtMillis = System.currentTimeMillis()
                        )
                    }
                }
            }.getOrElse { err ->
                UpdateCheckState.Error(
                    err.message?.takeIf { it.isNotBlank() }
                        ?: "No se pudo verificar si hay actualizaciones. Revisa tu conexión."
                )
            }
        }

    companion object {
        fun normalizeVersion(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V").trim()

        fun isRemoteVersionNewer(currentRaw: String, remoteRaw: String): Boolean {
            val currentParts = parseNumericParts(currentRaw)
            val remoteParts = parseNumericParts(remoteRaw)
            if (remoteParts.isEmpty()) return false
            val maxLen = maxOf(currentParts.size, remoteParts.size)
            for (i in 0 until maxLen) {
                val c = currentParts.getOrElse(i) { 0 }
                val r = remoteParts.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }
            return false
        }

        private fun parseNumericParts(version: String): List<Int> {
            val clean = normalizeVersion(version).substringBefore("-").substringBefore("+")
            return clean.split(".").mapNotNull { it.trim().toIntOrNull() }
        }
    }
}
