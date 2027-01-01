package com.example.data.local

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class PendingEventType(val key: String) {
    MISSED_TOQUE("missed_toque"),
    PENDING_CHAT("pending_chat");

    companion object {
        fun fromKey(key: String?): PendingEventType =
            entries.firstOrNull { it.key == key } ?: PENDING_CHAT
    }
}

data class PendingEvent(
    val id: String,
    val type: PendingEventType,
    val channelId: Long,
    val channelCode: String,
    val title: String,
    val subtitle: String,
    val createdAt: Long = System.currentTimeMillis()
)

enum class AppThemeMode(val key: String, val label: String, val subtitle: String) {
    AUTO("auto", "Automático", "Sigue el tema del sistema"),
    DARK("dark", "Oscuro", "Ideal para poca luz"),
    LIGHT("light", "Claro", "Mayor brillo de día");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

enum class VoiceFilterOption(
    val key: String,
    val label: String,
    val description: String,
    val pitchMultiplier: Float
) {
    NORMAL("normal", "Natural", "Sin alteración, voz original", 1.0f),
    STUDIO("studio", "Estudio HD", "Mayor claridad y presencia vocal", 1.0f),
    RADIO("radio", "Radio táctica", "Estilo walkie-talkie clásico", 0.96f),
    DEEP("deep", "Voz grave", "Tono más profundo y firme", 0.78f),
    HIGH("high", "Voz aguda", "Tono más ligero y brillante", 1.28f),
    ROBOT("robot", "Robótico", "Modulación metálica digital", 0.88f),
    CAVE("cave", "Eco ligero", "Resonancia con amplitud suave", 0.94f);

    companion object {
        fun fromKey(key: String?): VoiceFilterOption =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

data class MicSettings(
    val gainPercent: Float = 100f,
    val noiseSuppression: Boolean = true,
    val autoGainControl: Boolean = true,
    val echoCancellation: Boolean = true,
    val highQualityAudio: Boolean = true,
    val voiceFilterKey: String = VoiceFilterOption.NORMAL.key,
    val filterIntensity: Float = 0.7f
) {
    val voiceFilter: VoiceFilterOption
        get() = VoiceFilterOption.fromKey(voiceFilterKey)
}

enum class AvatarOption(val key: String, val label: String) {
    PERSON("person", "Operador"),
    RADIO("radio", "Radio"),
    HEADSET("headset", "Diadema"),
    SHIELD("shield", "Escudo"),
    BOLT("bolt", "Rayo"),
    STAR("star", "Estrella"),
    EXPLORE("explore", "Brújula"),
    FLASH("flash", "Señal");

    companion object {
        fun fromKey(key: String?): AvatarOption =
            entries.firstOrNull { it.key == key } ?: PERSON
    }
}

enum class NotificationToneOption(val key: String, val label: String) {
    CLASSIC("classic", "Radio clásica"),
    DOUBLE_BEEP("double", "Doble pulso"),
    HIGH_CHIRP("chirp", "Tono agudo"),
    SILENT("silent", "Silencioso");

    companion object {
        fun fromKey(key: String?): NotificationToneOption =
            entries.firstOrNull { it.key == key } ?: CLASSIC
    }
}

data class CustomToneRecord(
    val id: String,
    val name: String,
    val filePath: String,
    val isFromServer: Boolean = false
)

data class CustomStickerRecord(
    val id: String,
    val filePath: String,
    val label: String = ""
)

data class UserProfile(
    val displayName: String = "Operador 01",
    val phoneNumber: String = "",
    val description: String = "",
    val avatarKey: String = AvatarOption.PERSON.key,
    val avatarPhotoPath: String = "",
    val notificationToneKey: String = NotificationToneOption.CLASSIC.key,
    val customToneId: String = "",
    val customTonePath: String = "",
    val holdToTalk: Boolean = false,
    val rogerBeepEnabled: Boolean = true,
    val themeModeKey: String = AppThemeMode.DARK.key,
    val micSettings: MicSettings = MicSettings(),
    val lastChannelId: Long = -1L
) {
    val avatarOption: AvatarOption
        get() = AvatarOption.fromKey(avatarKey)

    val notificationTone: NotificationToneOption
        get() = NotificationToneOption.fromKey(notificationToneKey)

    val themeMode: AppThemeMode
        get() = AppThemeMode.fromKey(themeModeKey)
}

class PreferencesManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "fenixtalk_prefs",
        Context.MODE_PRIVATE
    )

    fun loadProfile(): UserProfile {
        return UserProfile(
            displayName = prefs.getString(KEY_NAME, "Operador 01") ?: "Operador 01",
            phoneNumber = prefs.getString(KEY_PHONE, "") ?: "",
            description = prefs.getString(KEY_DESCRIPTION, "") ?: "",
            avatarKey = prefs.getString(KEY_AVATAR, AvatarOption.PERSON.key) ?: AvatarOption.PERSON.key,
            avatarPhotoPath = prefs.getString(KEY_AVATAR_PHOTO, "") ?: "",
            notificationToneKey = prefs.getString(KEY_TONE, NotificationToneOption.CLASSIC.key)
                ?: NotificationToneOption.CLASSIC.key,
            customToneId = prefs.getString(KEY_CUSTOM_TONE_ID, "") ?: "",
            customTonePath = prefs.getString(KEY_CUSTOM_TONE_PATH, "") ?: "",
            holdToTalk = prefs.getBoolean(KEY_HOLD_TO_TALK, false),
            rogerBeepEnabled = prefs.getBoolean(KEY_ROGER_BEEP, true),
            themeModeKey = prefs.getString(KEY_THEME_MODE, AppThemeMode.DARK.key) ?: AppThemeMode.DARK.key,
            micSettings = loadMicSettings(),
            lastChannelId = prefs.getLong(KEY_LAST_CHANNEL_ID, -1L)
        )
    }

    fun loadMicSettings(): MicSettings {
        return MicSettings(
            gainPercent = prefs.getFloat(KEY_MIC_GAIN, 100f).coerceIn(50f, 200f),
            noiseSuppression = prefs.getBoolean(KEY_MIC_NOISE_SUPP, true),
            autoGainControl = prefs.getBoolean(KEY_MIC_AGC, true),
            echoCancellation = prefs.getBoolean(KEY_MIC_ECHO_CANCEL, true),
            highQualityAudio = prefs.getBoolean(KEY_MIC_HQ, true),
            voiceFilterKey = prefs.getString(KEY_MIC_FILTER, VoiceFilterOption.NORMAL.key)
                ?: VoiceFilterOption.NORMAL.key,
            filterIntensity = prefs.getFloat(KEY_MIC_FILTER_INTENSITY, 0.7f).coerceIn(0f, 1f)
        )
    }

    fun saveMicSettings(settings: MicSettings) {
        prefs.edit()
            .putFloat(KEY_MIC_GAIN, settings.gainPercent.coerceIn(50f, 200f))
            .putBoolean(KEY_MIC_NOISE_SUPP, settings.noiseSuppression)
            .putBoolean(KEY_MIC_AGC, settings.autoGainControl)
            .putBoolean(KEY_MIC_ECHO_CANCEL, settings.echoCancellation)
            .putBoolean(KEY_MIC_HQ, settings.highQualityAudio)
            .putString(KEY_MIC_FILTER, settings.voiceFilter.key)
            .putFloat(KEY_MIC_FILTER_INTENSITY, settings.filterIntensity.coerceIn(0f, 1f))
            .apply()
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
    }

    fun saveAvatarPhotoPath(path: String) {
        prefs.edit().putString(KEY_AVATAR_PHOTO, path).apply()
    }

    fun saveIdentity(
        displayName: String,
        phoneNumber: String,
        avatarKey: String,
        notificationToneKey: String,
        description: String = ""
    ) {
        val tone = NotificationToneOption.fromKey(notificationToneKey)
        prefs.edit()
            .putString(KEY_NAME, displayName.trim().ifEmpty { "Operador 01" })
            .putString(KEY_PHONE, phoneNumber.trim())
            .putString(KEY_DESCRIPTION, description.trim())
            .putString(KEY_AVATAR, AvatarOption.fromKey(avatarKey).key)
            .putString(KEY_TONE, tone.key)
            .putBoolean(KEY_ROGER_BEEP, tone != NotificationToneOption.SILENT)
            .apply()
    }

    fun saveAvatar(avatarKey: String) {
        prefs.edit().putString(KEY_AVATAR, AvatarOption.fromKey(avatarKey).key).apply()
    }

    fun saveNotificationTone(toneKey: String) {
        val tone = NotificationToneOption.fromKey(toneKey)
        prefs.edit()
            .putString(KEY_TONE, tone.key)
            .putString(KEY_CUSTOM_TONE_ID, "")
            .putString(KEY_CUSTOM_TONE_PATH, "")
            .putBoolean(KEY_ROGER_BEEP, tone != NotificationToneOption.SILENT)
            .apply()
    }

    fun saveActiveCustomTone(toneId: String, filePath: String) {
        prefs.edit()
            .putString(KEY_CUSTOM_TONE_ID, toneId)
            .putString(KEY_CUSTOM_TONE_PATH, filePath)
            .putBoolean(KEY_ROGER_BEEP, true)
            .apply()
    }

    fun loadCustomTones(): List<CustomToneRecord> {
        val raw = prefs.getString(KEY_CUSTOM_TONES_LIST, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        CustomToneRecord(
                            id = obj.optString("id"),
                            name = obj.optString("name"),
                            filePath = obj.optString("filePath"),
                            isFromServer = obj.optBoolean("isFromServer", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomTones(tones: List<CustomToneRecord>) {
        val arr = JSONArray()
        tones.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("filePath", t.filePath)
                    put("isFromServer", t.isFromServer)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_TONES_LIST, arr.toString()).apply()
    }

    fun loadCustomStickers(): List<CustomStickerRecord> {
        val raw = prefs.getString(KEY_CUSTOM_STICKERS_LIST, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        CustomStickerRecord(
                            id = obj.optString("id"),
                            filePath = obj.optString("filePath"),
                            label = obj.optString("label")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomStickers(stickers: List<CustomStickerRecord>) {
        val arr = JSONArray()
        stickers.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("filePath", s.filePath)
                    put("label", s.label)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_STICKERS_LIST, arr.toString()).apply()
    }

    fun loadInstalledStickerPackIds(): Set<String> =
        prefs.getStringSet(KEY_INSTALLED_STICKER_PACKS, emptySet())?.toSet() ?: emptySet()

    fun saveInstalledStickerPackIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_INSTALLED_STICKER_PACKS, ids.toSet()).apply()
    }

    fun saveHoldToTalk(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HOLD_TO_TALK, enabled).apply()
    }

    fun saveLastChannelId(channelId: Long) {
        prefs.edit().putLong(KEY_LAST_CHANNEL_ID, channelId).apply()
    }

    fun loadServerUrl(): String = prefs.getString(KEY_SERVER_URL, "") ?: ""

    fun saveServerUrl(url: String) {
        prefs.edit().putString(KEY_SERVER_URL, url.trim()).apply()
    }

    fun loadAuthToken(): String = prefs.getString(KEY_AUTH_TOKEN, "") ?: ""

    fun saveAuthToken(token: String) {
        prefs.edit().putString(KEY_AUTH_TOKEN, token.trim()).apply()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun setLoggedIn(loggedIn: Boolean) {
        prefs.edit().putBoolean(KEY_IS_LOGGED_IN, loggedIn).apply()
    }

    fun loadUsername(): String = prefs.getString(KEY_USERNAME, "") ?: ""

    fun saveUsername(username: String) {
        prefs.edit().putString(KEY_USERNAME, username.trim().lowercase()).apply()
    }

    fun loadLocalPasswordHash(): String = prefs.getString(KEY_LOCAL_PASSWORD_HASH, "") ?: ""

    fun saveLocalPasswordHash(hash: String) {
        prefs.edit().putString(KEY_LOCAL_PASSWORD_HASH, hash).apply()
    }

    fun loadBoundDeviceHash(): String = prefs.getString(KEY_BOUND_DEVICE_HASH, "") ?: ""

    fun saveBoundDeviceHash(hash: String) {
        prefs.edit().putString(KEY_BOUND_DEVICE_HASH, hash).apply()
    }

    fun loadFallbackDeviceId(): String = prefs.getString(KEY_FALLBACK_DEVICE_ID, "") ?: ""

    fun saveFallbackDeviceId(id: String) {
        prefs.edit().putString(KEY_FALLBACK_DEVICE_ID, id).apply()
    }

    fun loadAuthNotice(): String = prefs.getString(KEY_AUTH_NOTICE, "") ?: ""

    fun saveAuthNotice(notice: String) {
        prefs.edit().putString(KEY_AUTH_NOTICE, notice).apply()
    }

    fun loadPendingEvents(): List<PendingEvent> {
        val raw = prefs.getString(KEY_PENDING_EVENTS, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        PendingEvent(
                            id = obj.optString("id"),
                            type = PendingEventType.fromKey(obj.optString("type")),
                            channelId = obj.optLong("channelId", -1L),
                            channelCode = obj.optString("channelCode"),
                            title = obj.optString("title"),
                            subtitle = obj.optString("subtitle"),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePendingEvents(events: List<PendingEvent>) {
        val arr = JSONArray()
        events.take(40).forEach { event ->
            arr.put(
                JSONObject().apply {
                    put("id", event.id)
                    put("type", event.type.key)
                    put("channelId", event.channelId)
                    put("channelCode", event.channelCode)
                    put("title", event.title)
                    put("subtitle", event.subtitle)
                    put("createdAt", event.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_PENDING_EVENTS, arr.toString()).apply()
    }

    fun clearSessionOnly(notice: String = "") {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, false)
            .putString(KEY_AUTH_TOKEN, "")
            .putString(KEY_AUTH_NOTICE, notice)
            .apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_NAME = "user_display_name"
        const val KEY_PHONE = "user_phone_number"
        const val KEY_DESCRIPTION = "user_description"
        const val KEY_AVATAR = "user_avatar_key"
        const val KEY_AVATAR_PHOTO = "user_avatar_photo_path"
        const val KEY_TONE = "user_notification_tone"
        const val KEY_HOLD_TO_TALK = "hold_to_talk_mode"
        const val KEY_ROGER_BEEP = "roger_beep_enabled"
        const val KEY_THEME_MODE = "app_theme_mode"
        const val KEY_MIC_GAIN = "mic_gain_percent"
        const val KEY_MIC_NOISE_SUPP = "mic_noise_suppression"
        const val KEY_MIC_AGC = "mic_auto_gain_control"
        const val KEY_MIC_ECHO_CANCEL = "mic_echo_cancellation"
        const val KEY_MIC_HQ = "mic_high_quality"
        const val KEY_MIC_FILTER = "mic_voice_filter"
        const val KEY_MIC_FILTER_INTENSITY = "mic_filter_intensity"
        const val KEY_LAST_CHANNEL_ID = "last_channel_id"
        const val KEY_SERVER_URL = "cloudflare_server_url"
        const val KEY_AUTH_TOKEN = "cloudflare_auth_token"
        const val KEY_IS_LOGGED_IN = "auth_is_logged_in"
        const val KEY_USERNAME = "auth_username"
        const val KEY_LOCAL_PASSWORD_HASH = "auth_local_password_hash"
        const val KEY_BOUND_DEVICE_HASH = "auth_bound_device_hash"
        const val KEY_FALLBACK_DEVICE_ID = "auth_fallback_device_id"
        const val KEY_AUTH_NOTICE = "auth_notice_message"
        const val KEY_PENDING_EVENTS = "pending_notification_events"
        const val KEY_CUSTOM_TONE_ID = "active_custom_tone_id"
        const val KEY_CUSTOM_TONE_PATH = "active_custom_tone_path"
        const val KEY_CUSTOM_TONES_LIST = "saved_custom_tones_list"
        const val KEY_CUSTOM_STICKERS_LIST = "saved_custom_stickers_list"
        const val KEY_INSTALLED_STICKER_PACKS = "installed_sticker_pack_ids"
    }
}
