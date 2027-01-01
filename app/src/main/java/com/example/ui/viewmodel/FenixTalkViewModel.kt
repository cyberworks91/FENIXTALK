package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.audio.RadioAudioEngine
import com.example.data.local.AppDatabase
import com.example.data.local.AppThemeMode
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelMemberEntity
import com.example.data.local.ContactEntity
import com.example.data.local.CustomStickerRecord
import com.example.data.local.CustomToneRecord
import com.example.data.local.DeviceIdentity
import com.example.data.local.MessageEntity
import com.example.data.local.MessageType
import com.example.data.local.MicSettings
import com.example.data.local.NotificationToneOption
import com.example.data.local.PendingEvent
import com.example.data.local.PendingEventType
import com.example.data.local.PreferencesManager
import com.example.data.local.UserProfile
import com.example.data.remote.AdminAccountSummary
import com.example.data.remote.AdminChannelRecord
import com.example.data.remote.AdminOverview
import com.example.data.remote.AdminUserRecord
import com.example.data.remote.AppUpdateChecker
import com.example.data.remote.CloudflareApiClient
import com.example.data.remote.CloudflareConfig
import com.example.data.remote.RemoteStickerPack
import com.example.data.remote.ServerConnectionStatus
import com.example.data.remote.ServerToneItem
import com.example.data.remote.SessionReplacedException
import com.example.data.remote.UpdateCheckState
import com.example.data.repository.RadioRepository
import com.example.ui.components.StickerCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.WebSocket
import org.json.JSONObject
import java.io.File

enum class AppScreen {
    HOME,
    ROOM,
    CHANNEL_SETTINGS,
    USER_SETTINGS,
    MIC_SETTINGS
}

enum class HomeTab {
    CHATS,
    CANALES
}

enum class RoomMode {
    RADIO,
    CHAT
}

data class TransmissionState(
    val isTransmitting: Boolean = false,
    val isSavingToDevice: Boolean = false,
    val elapsedMs: Long = 0L
)

data class PlaybackState(
    val playingMessageId: Long? = null,
    val positionMs: Int = 0,
    val durationMs: Int = 0
) {
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

data class AuthUiState(
    val isAuthenticated: Boolean = false,
    val username: String = "",
    val androidIdPreview: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val noticeMessage: String? = null
)

data class IncomingToqueAlert(
    val id: String,
    val channelCode: String,
    val localChannelId: Long?,
    val senderName: String,
    val senderPhone: String,
    val durationMs: Long = 10_000L,
    val receivedAtMs: Long = System.currentTimeMillis()
)

data class OutgoingToqueState(
    val id: String,
    val channelId: Long,
    val channelCode: String,
    val targetName: String,
    val targetPhone: String,
    val durationMs: Long = 10_000L,
    val isAccepted: Boolean = false,
    val responderName: String = ""
)

data class PendingInviteContact(
    val displayName: String,
    val phoneNumber: String,
    val alias: String,
    val openChannelImmediately: Boolean,
    val canSaveAnyway: Boolean = true
)

data class AdminPortalState(
    val isVisible: Boolean = false,
    val isAuthenticated: Boolean = false,
    val isTempLocalMode: Boolean = false,
    val isLoading: Boolean = false,
    val hasServerAdmins: Boolean = false,
    val adminUsername: String = "",
    val adminsList: List<AdminAccountSummary> = emptyList(),
    val overview: AdminOverview? = null,
    val usersList: List<AdminUserRecord> = emptyList(),
    val channelsList: List<AdminChannelRecord> = emptyList(),
    val serverTones: List<ServerToneItem> = emptyList(),
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class FenixTalkViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getInstance(application)
    private val repository = RadioRepository(
        context = application,
        channelDao = database.channelDao(),
        channelMemberDao = database.channelMemberDao(),
        contactDao = database.contactDao(),
        messageDao = database.messageDao()
    )
    private val prefs = PreferencesManager(application)
    private val androidId: String = DeviceIdentity.getAndroidId(application, prefs)
    private val audioEngine = RadioAudioEngine(application)
    private val cloudClient = CloudflareApiClient()
    private val appUpdateChecker = AppUpdateChecker()
    private var activeRoomSocket: WebSocket? = null
    private val syncedChannelCodes = mutableSetOf<String>()

    private val _authState = MutableStateFlow(
        AuthUiState(
            isAuthenticated = prefs.isLoggedIn(),
            username = prefs.loadUsername(),
            androidIdPreview = androidId.takeLast(6).uppercase(),
            noticeMessage = prefs.loadAuthNotice().takeIf { it.isNotBlank() }
        )
    )
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _homeTab = MutableStateFlow(HomeTab.CANALES)
    val homeTab: StateFlow<HomeTab> = _homeTab.asStateFlow()

    private val _roomMode = MutableStateFlow(RoomMode.RADIO)
    val roomMode: StateFlow<RoomMode> = _roomMode.asStateFlow()

    private val _userProfile = MutableStateFlow(prefs.loadProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _activeChannelId = MutableStateFlow<Long?>(null)
    val activeChannelId: StateFlow<Long?> = _activeChannelId.asStateFlow()

    private val _unlockedPrivateIds = MutableStateFlow<Set<Long>>(emptySet())

    private val _transmissionState = MutableStateFlow(TransmissionState())
    val transmissionState: StateFlow<TransmissionState> = _transmissionState.asStateFlow()

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _pendingPinChannel = MutableStateFlow<ChannelEntity?>(null)
    val pendingPinChannel: StateFlow<ChannelEntity?> = _pendingPinChannel.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _serverUrl = MutableStateFlow(CloudflareConfig.SERVER_URL)
    val serverUrl: StateFlow<String> = _serverUrl.asStateFlow()

    private val _serverStatus = MutableStateFlow(
        if (!CloudflareConfig.isConfigured()) ServerConnectionStatus.UNCONFIGURED
        else ServerConnectionStatus.CONNECTING
    )
    val serverStatus: StateFlow<ServerConnectionStatus> = _serverStatus.asStateFlow()

    private val _isMicTesting = MutableStateFlow(false)
    val isMicTesting: StateFlow<Boolean> = _isMicTesting.asStateFlow()

    private val _micTestLevel = MutableStateFlow(0f)
    val micTestLevel: StateFlow<Float> = _micTestLevel.asStateFlow()

    private val _incomingToque = MutableStateFlow<IncomingToqueAlert?>(null)
    val incomingToque: StateFlow<IncomingToqueAlert?> = _incomingToque.asStateFlow()

    private val _outgoingToque = MutableStateFlow<OutgoingToqueState?>(null)
    val outgoingToque: StateFlow<OutgoingToqueState?> = _outgoingToque.asStateFlow()

    private val _pendingEvents = MutableStateFlow(prefs.loadPendingEvents())
    val pendingEvents: StateFlow<List<PendingEvent>> = _pendingEvents.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _pendingInviteContact = MutableStateFlow<PendingInviteContact?>(null)
    val pendingInviteContact: StateFlow<PendingInviteContact?> = _pendingInviteContact.asStateFlow()

    private val _adminPortalState = MutableStateFlow(AdminPortalState())
    val adminPortalState: StateFlow<AdminPortalState> = _adminPortalState.asStateFlow()
    private var adminSessionToken: String? = null

    private val _customTones = MutableStateFlow(prefs.loadCustomTones())
    val customTones: StateFlow<List<CustomToneRecord>> = _customTones.asStateFlow()

    private val _serverTones = MutableStateFlow<List<ServerToneItem>>(emptyList())
    val serverTones: StateFlow<List<ServerToneItem>> = _serverTones.asStateFlow()

    private val _customStickers = MutableStateFlow(prefs.loadCustomStickers())
    val customStickers: StateFlow<List<CustomStickerRecord>> = _customStickers.asStateFlow()

    private val _stickerPacks = MutableStateFlow<List<RemoteStickerPack>>(StickerCatalog.fallbackPacks)
    val stickerPacks: StateFlow<List<RemoteStickerPack>> = _stickerPacks.asStateFlow()

    private val _installedStickerPackIds = MutableStateFlow(prefs.loadInstalledStickerPackIds())
    val installedStickerPackIds: StateFlow<Set<String>> = _installedStickerPackIds.asStateFlow()

    private var txTimerJob: Job? = null
    private var playbackProgressJob: Job? = null
    private var micTestJob: Job? = null
    private var toqueTimerJob: Job? = null
    private var outgoingToqueTimerJob: Job? = null

    val channels: StateFlow<List<ChannelEntity>> = repository.channels
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val contacts: StateFlow<List<ContactEntity>> = repository.contacts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val activeMessages: StateFlow<List<MessageEntity>> = _activeChannelId
        .flatMapLatest { channelId ->
            if (channelId == null) flowOf(emptyList())
            else repository.observeMessages(channelId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val activeMembers: StateFlow<List<ChannelMemberEntity>> = _activeChannelId
        .flatMapLatest { channelId ->
            if (channelId == null) flowOf(emptyList())
            else repository.observeMembers(channelId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val activeMessageCount: StateFlow<Int> = _activeChannelId
        .flatMapLatest { channelId ->
            if (channelId == null) flowOf(0)
            else repository.observeMessageCount(channelId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    init {
        viewModelScope.launch {
            val profile = _userProfile.value
            repository.ensureDefaultChannels(profile.displayName, profile.phoneNumber, profile.description)
            val activeUrl = CloudflareConfig.activeBaseUrl()
            if (activeUrl.isNotBlank() && prefs.isLoggedIn() && prefs.loadAuthToken().isNotBlank()) {
                verifyActiveCloudSession()
                refreshServerTones(silent = true)
                refreshStickerPacks(silent = true)
            } else if (activeUrl.isNotBlank()) {
                val ok = cloudClient.healthCheck(activeUrl).getOrDefault(false)
                _serverStatus.value = if (ok) ServerConnectionStatus.CONNECTED else ServerConnectionStatus.ERROR
                if (ok) {
                    refreshServerTones(silent = true)
                    refreshStickerPacks(silent = true)
                }
            }
        }
    }

    fun clearAuthMessages() {
        _authState.update { it.copy(errorMessage = null) }
    }

    fun registerAccount(
        rawUsername: String,
        rawPhone: String,
        password: String,
        confirmPassword: String
    ) {
        val username = rawUsername.trim().lowercase()
        val phone = rawPhone.trim()
        val normalizedServer = CloudflareConfig.activeBaseUrl()
        val usernameRegex = Regex("^[a-z0-9._-]{3,32}$")

        if (!usernameRegex.matches(username)) {
            _authState.update {
                it.copy(errorMessage = "El usuario debe tener entre 3 y 32 caracteres (letras, números, . _ -).")
            }
            return
        }
        if (username == DeviceIdentity.TEST_USER_USERNAME) {
            _authState.update {
                it.copy(errorMessage = "Ese nombre de usuario ya está reservado. Inicia sesión o elige otro.")
            }
            return
        }
        if (phone.isNotBlank() && phone.replace(Regex("\\D"), "").length < 6) {
            _authState.update {
                it.copy(errorMessage = "Si escribes un teléfono, debe tener al menos 6 dígitos. También puedes dejarlo vacío.")
            }
            return
        }
        if (password.length < 6) {
            _authState.update {
                it.copy(errorMessage = "La contraseña debe tener al menos 6 caracteres.")
            }
            return
        }
        if (password != confirmPassword) {
            _authState.update {
                it.copy(errorMessage = "Las contraseñas no coinciden.")
            }
            return
        }

        _authState.update { it.copy(isLoading = true, errorMessage = null, noticeMessage = null) }
        viewModelScope.launch {
            if (normalizedServer.isNotBlank()) {
                _serverStatus.value = ServerConnectionStatus.CONNECTING

                cloudClient.registerAccount(
                    rawBaseUrl = normalizedServer,
                    username = username,
                    password = password,
                    confirmPassword = confirmPassword,
                    phoneNumber = phone,
                    androidId = androidId,
                    displayName = username,
                    description = _userProfile.value.description,
                    avatarKey = _userProfile.value.avatarKey
                ).onSuccess { result ->
                    prefs.saveAuthToken(result.token)
                    prefs.saveUsername(result.username.ifBlank { username })
                    prefs.saveBoundDeviceHash(DeviceIdentity.hashDeviceId(androidId))
                    prefs.saveIdentity(
                        displayName = result.displayName.ifBlank { username },
                        phoneNumber = result.phoneRaw.ifBlank { phone },
                        avatarKey = result.avatarKey,
                        notificationToneKey = _userProfile.value.notificationToneKey,
                        description = result.description
                    )
                    prefs.setLoggedIn(true)
                    prefs.saveAuthNotice("")
                    val updatedProfile = prefs.loadProfile()
                    _userProfile.value = updatedProfile
                    repository.ensureDefaultChannels(
                        updatedProfile.displayName,
                        updatedProfile.phoneNumber,
                        updatedProfile.description
                    )
                    _serverStatus.value = ServerConnectionStatus.CONNECTED
                    _authState.update {
                        it.copy(
                            isAuthenticated = true,
                            username = result.username.ifBlank { username },
                            isLoading = false,
                            errorMessage = null,
                            noticeMessage = null
                        )
                    }
                    syncPendingMessagesFromServer()
                    emitToast("Cuenta creada. ¡Bienvenido a FenixTalk!")
                }.onFailure { err ->
                    _serverStatus.value = ServerConnectionStatus.ERROR
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "No se pudo completar el registro."
                        )
                    }
                }
            } else {
                val currentDeviceHash = DeviceIdentity.hashDeviceId(androidId)
                val existingBoundHash = prefs.loadBoundDeviceHash()
                val existingPasswordHash = prefs.loadLocalPasswordHash()
                if (existingBoundHash == currentDeviceHash && existingPasswordHash.isNotBlank()) {
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Este dispositivo ya tiene una cuenta registrada (${prefs.loadUsername()}). Inicia sesión."
                        )
                    }
                    return@launch
                }

                val hashedPassword = withContext(Dispatchers.Default) {
                    DeviceIdentity.hashPassword(password)
                }
                prefs.saveUsername(username)
                prefs.saveLocalPasswordHash(hashedPassword)
                prefs.saveBoundDeviceHash(currentDeviceHash)
                prefs.saveIdentity(
                    displayName = username,
                    phoneNumber = phone,
                    avatarKey = _userProfile.value.avatarKey,
                    notificationToneKey = _userProfile.value.notificationToneKey,
                    description = _userProfile.value.description
                )
                prefs.setLoggedIn(true)
                prefs.saveAuthNotice("")
                val updatedProfile = prefs.loadProfile()
                _userProfile.value = updatedProfile
                repository.ensureDefaultChannels(
                    updatedProfile.displayName,
                    updatedProfile.phoneNumber,
                    updatedProfile.description
                )
                _authState.update {
                    it.copy(
                        isAuthenticated = true,
                        username = username,
                        isLoading = false,
                        errorMessage = null,
                        noticeMessage = null
                    )
                }
                emitToast("Cuenta registrada en este dispositivo")
            }
        }
    }

    fun loginAccount(rawUsername: String, password: String) {
        val username = rawUsername.trim().lowercase()
        val normalizedServer = CloudflareConfig.activeBaseUrl()

        if (username.isBlank() || password.isBlank()) {
            _authState.update { it.copy(errorMessage = "Ingresa tu usuario y contraseña.") }
            return
        }

        _authState.update { it.copy(isLoading = true, errorMessage = null, noticeMessage = null) }
        viewModelScope.launch {
            if (normalizedServer.isNotBlank()) {
                _serverStatus.value = ServerConnectionStatus.CONNECTING

                cloudClient.loginAccount(
                    rawBaseUrl = normalizedServer,
                    username = username,
                    password = password,
                    androidId = androidId
                ).onSuccess { result ->
                    prefs.saveAuthToken(result.token)
                    prefs.saveUsername(result.username.ifBlank { username })
                    prefs.saveBoundDeviceHash(DeviceIdentity.hashDeviceId(androidId))
                    prefs.saveIdentity(
                        displayName = result.displayName.ifBlank { username },
                        phoneNumber = result.phoneRaw,
                        avatarKey = result.avatarKey,
                        notificationToneKey = _userProfile.value.notificationToneKey,
                        description = result.description
                    )
                    prefs.setLoggedIn(true)
                    prefs.saveAuthNotice("")
                    val updatedProfile = prefs.loadProfile()
                    _userProfile.value = updatedProfile
                    repository.ensureDefaultChannels(
                        updatedProfile.displayName,
                        updatedProfile.phoneNumber,
                        updatedProfile.description
                    )
                    _serverStatus.value = ServerConnectionStatus.CONNECTED
                    _authState.update {
                        it.copy(
                            isAuthenticated = true,
                            username = result.username.ifBlank { username },
                            isLoading = false,
                            errorMessage = null,
                            noticeMessage = null
                        )
                    }
                    syncPendingMessagesFromServer()
                    emitToast(
                        if (result.replacedOtherDevice) {
                            "Sesión iniciada. Se cerró tu sesión en el otro dispositivo."
                        } else {
                            "Sesión iniciada"
                        }
                    )
                }.onFailure { err ->
                    _serverStatus.value = ServerConnectionStatus.ERROR
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Usuario o contraseña incorrectos."
                        )
                    }
                }
            } else {
                val isTestUser = withContext(Dispatchers.Default) {
                    DeviceIdentity.verifyTestUserCredentials(username, password)
                }
                if (isTestUser) {
                    prefs.saveUsername(DeviceIdentity.TEST_USER_USERNAME)
                    prefs.saveBoundDeviceHash(DeviceIdentity.hashDeviceId(androidId))
                    prefs.saveIdentity(
                        displayName = "Prueba",
                        phoneNumber = _userProfile.value.phoneNumber.ifBlank { "+0000000000" },
                        avatarKey = "person",
                        notificationToneKey = _userProfile.value.notificationToneKey,
                        description = "Cuenta de prueba FenixTalk"
                    )
                    prefs.setLoggedIn(true)
                    prefs.saveAuthNotice("")
                    val updatedProfile = prefs.loadProfile()
                    _userProfile.value = updatedProfile
                    repository.ensureDefaultChannels(
                        updatedProfile.displayName,
                        updatedProfile.phoneNumber,
                        updatedProfile.description
                    )
                    _authState.update {
                        it.copy(
                            isAuthenticated = true,
                            username = DeviceIdentity.TEST_USER_USERNAME,
                            isLoading = false,
                            errorMessage = null,
                            noticeMessage = null
                        )
                    }
                    emitToast("Sesión iniciada como prueba")
                    return@launch
                }

                val savedUser = prefs.loadUsername().trim().lowercase()
                val savedHash = prefs.loadLocalPasswordHash()
                if (savedUser.isBlank() || savedHash.isBlank() || savedUser != username) {
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Usuario o contraseña incorrectos."
                        )
                    }
                    return@launch
                }
                val valid = withContext(Dispatchers.Default) {
                    DeviceIdentity.verifyPassword(password, savedHash)
                }
                if (!valid) {
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Usuario o contraseña incorrectos."
                        )
                    }
                    return@launch
                }
                prefs.saveBoundDeviceHash(DeviceIdentity.hashDeviceId(androidId))
                prefs.setLoggedIn(true)
                prefs.saveAuthNotice("")
                _authState.update {
                    it.copy(
                        isAuthenticated = true,
                        username = savedUser,
                        isLoading = false,
                        errorMessage = null,
                        noticeMessage = null
                    )
                }
                emitToast("Sesión iniciada")
            }
        }
    }

    fun verifyActiveCloudSession() {
        val url = CloudflareConfig.activeBaseUrl()
        val token = prefs.loadAuthToken()
        if (!_authState.value.isAuthenticated || url.isBlank() || token.isBlank()) return
        viewModelScope.launch {
            cloudClient.verifySession(url, token, androidId).onSuccess {
                _serverStatus.value = ServerConnectionStatus.CONNECTED
                syncPendingMessagesFromServer()
            }.onFailure { err ->
                if (err is SessionReplacedException) {
                    forceLogoutForOtherDevice(err.message)
                } else {
                    _serverStatus.value = ServerConnectionStatus.ERROR
                }
            }
        }
    }

    fun logoutSession() {
        val url = CloudflareConfig.activeBaseUrl()
        val token = prefs.loadAuthToken()
        stopMicTest()
        cancelTransmission()
        stopPlayback()
        dismissIncomingToqueSilent()
        dismissOutgoingToqueSilent()
        closeRoomSocket()
        syncedChannelCodes.clear()
        viewModelScope.launch {
            if (url.isNotBlank() && token.isNotBlank()) {
                cloudClient.logout(url, token, androidId)
            }
            prefs.clearSessionOnly(notice = "")
            _currentScreen.value = AppScreen.HOME
            _activeChannelId.value = null
            _authState.update {
                it.copy(
                    isAuthenticated = false,
                    isLoading = false,
                    errorMessage = null,
                    noticeMessage = null
                )
            }
            emitToast("Sesión cerrada")
        }
    }

    private fun forceLogoutForOtherDevice(customMessage: String? = null) {
        val msg = customMessage?.takeIf { it.isNotBlank() }
            ?: "Se inició sesión en otro dispositivo. Se cerró tu sesión aquí."
        stopMicTest()
        cancelTransmission()
        stopPlayback()
        dismissIncomingToqueSilent()
        dismissOutgoingToqueSilent()
        closeRoomSocket()
        syncedChannelCodes.clear()
        prefs.clearSessionOnly(notice = msg)
        _currentScreen.value = AppScreen.HOME
        _activeChannelId.value = null
        _serverStatus.value = if (!CloudflareConfig.isConfigured()) {
            ServerConnectionStatus.UNCONFIGURED
        } else {
            ServerConnectionStatus.ERROR
        }
        _authState.update {
            it.copy(
                isAuthenticated = false,
                isLoading = false,
                errorMessage = null,
                noticeMessage = msg
            )
        }
        emitToast(msg)
    }

    fun selectHomeTab(tab: HomeTab) {
        _homeTab.value = tab
    }

    fun openUserSettings() {
        stopMicTest()
        _currentScreen.value = AppScreen.USER_SETTINGS
    }

    fun openMicSettings() {
        _currentScreen.value = AppScreen.MIC_SETTINGS
    }

    fun toggleRoomChatMode() {
        _roomMode.update { if (it == RoomMode.CHAT) RoomMode.RADIO else RoomMode.CHAT }
    }

    fun openChannelSettings() {
        if (_activeChannelId.value != null) {
            _currentScreen.value = AppScreen.CHANNEL_SETTINGS
        }
    }

    fun navigateBack(): Boolean {
        return when (_currentScreen.value) {
            AppScreen.HOME -> false
            AppScreen.MIC_SETTINGS -> {
                stopMicTest()
                _currentScreen.value = AppScreen.USER_SETTINGS
                true
            }
            AppScreen.USER_SETTINGS -> {
                stopMicTest()
                _currentScreen.value = AppScreen.HOME
                true
            }
            AppScreen.CHANNEL_SETTINGS -> {
                _currentScreen.value = AppScreen.ROOM
                true
            }
            AppScreen.ROOM -> {
                if (_roomMode.value == RoomMode.CHAT) {
                    _roomMode.value = RoomMode.RADIO
                    true
                } else {
                    exitRoomToHome()
                    true
                }
            }
        }
    }

    fun exitRoomToHome() {
        if (_transmissionState.value.isTransmitting) {
            cancelTransmission()
        }
        stopPlayback()
        closeRoomSocket()
        _roomMode.value = RoomMode.RADIO
        _currentScreen.value = AppScreen.HOME
    }

    fun requestOpenChannel(channel: ChannelEntity, startInChat: Boolean = false) {
        val needsPin = channel.isPrivate &&
            !channel.pinCode.isNullOrEmpty() &&
            !_unlockedPrivateIds.value.contains(channel.id)

        if (needsPin) {
            _pinError.value = null
            _pendingPinChannel.value = channel
        } else {
            enterRoom(channel.id, startInChat)
        }
    }

    fun confirmPin(pinInput: String) {
        val target = _pendingPinChannel.value ?: return
        if (pinInput.trim() == target.pinCode?.trim()) {
            _unlockedPrivateIds.update { it + target.id }
            _pendingPinChannel.value = null
            _pinError.value = null
            enterRoom(target.id, startInChat = target.isDirectChat)
            emitToast("Canal privado ${target.code} desbloqueado")
        } else {
            _pinError.value = "PIN incorrecto. Inténtalo de nuevo."
        }
    }

    fun dismissPinDialog() {
        _pendingPinChannel.value = null
        _pinError.value = null
    }

    private fun enterRoom(channelId: Long, startInChat: Boolean) {
        stopMicTest()
        if (_transmissionState.value.isTransmitting) {
            cancelTransmission()
        }
        stopPlayback()
        _activeChannelId.value = channelId
        clearPendingEventsForChannel(channelId)
        prefs.saveLastChannelId(channelId)
        val profile = _userProfile.value
        viewModelScope.launch {
            repository.ensureSelfMember(
                channelId = channelId,
                selfName = profile.displayName,
                selfPhone = profile.phoneNumber,
                selfDescription = profile.description,
                isAdmin = true
            )
        }
        _roomMode.value = if (startInChat) RoomMode.CHAT else RoomMode.RADIO
        _currentScreen.value = AppScreen.ROOM
        openRoomSocketIfConnected(channelId)
    }

    fun toggleSaveAudioForActiveChannel() {
        val currentId = _activeChannelId.value ?: return
        val currentChannel = channels.value.firstOrNull { it.id == currentId } ?: return
        val nextValue = !currentChannel.saveAudioEnabled
        if (_transmissionState.value.isTransmitting) {
            stopAndFinishTransmission()
        }
        viewModelScope.launch {
            repository.setSaveAudioEnabled(currentId, nextValue)
            emitToast(
                if (nextValue) {
                    "Guardado de audios activado"
                } else {
                    "Guardado de audios desactivado"
                }
            )
        }
    }

    fun updateActiveChannelDetails(name: String, description: String, iconKey: String) {
        val currentId = _activeChannelId.value ?: return
        val currentChannel = channels.value.firstOrNull { it.id == currentId } ?: return
        if (!currentChannel.ownerIsAdmin) {
            emitToast("Solo los administradores pueden editar este canal.")
            return
        }
        if (name.trim().isEmpty()) {
            emitToast("El nombre del canal no puede estar vacío.")
            return
        }
        viewModelScope.launch {
            repository.updateChannelDetails(currentId, name, description, iconKey)
            syncChannelWithServer(currentId, force = true)
            emitToast("Configuración del canal actualizada")
        }
    }

    fun addMemberToActiveChannel(displayName: String, phoneNumber: String) {
        val currentId = _activeChannelId.value ?: return
        val cleanPhone = phoneNumber.trim()
        if (cleanPhone.length < 6) {
            emitToast("Ingresa un número de teléfono válido.")
            return
        }
        viewModelScope.launch {
            repository.addMemberToChannel(currentId, displayName, cleanPhone, isAdmin = false)
            syncChannelWithServer(currentId, force = true)
            emitToast("Persona añadida al canal")
        }
    }

    fun toggleMemberAdminRole(member: ChannelMemberEntity) {
        val currentId = _activeChannelId.value ?: return
        val currentChannel = channels.value.firstOrNull { it.id == currentId } ?: return
        if (!currentChannel.ownerIsAdmin || member.isSelf) return
        val nextAdmin = !member.isAdmin
        viewModelScope.launch {
            repository.setMemberAdminRole(member.id, nextAdmin)
            emitToast(
                if (nextAdmin) "${member.displayName} ahora es administrador"
                else "Se quitó el cargo de administrador a ${member.displayName}"
            )
        }
    }

    fun removeMemberFromActiveChannel(member: ChannelMemberEntity) {
        val currentId = _activeChannelId.value ?: return
        val currentChannel = channels.value.firstOrNull { it.id == currentId } ?: return
        if (!currentChannel.ownerIsAdmin || member.isSelf) return
        viewModelScope.launch {
            repository.removeMemberFromChannel(member.id)
            syncChannelWithServer(currentId, force = true)
            emitToast("${member.displayName} eliminado del canal")
        }
    }

    fun leaveActiveChannel() {
        val currentId = _activeChannelId.value ?: return
        viewModelScope.launch {
            exitRoomToHome()
            _activeChannelId.value = null
            repository.deleteChannel(currentId)
            emitToast("Has salido del canal")
        }
    }

    fun createChannel(
        name: String,
        description: String,
        isPrivate: Boolean,
        pinCode: String?,
        contactPhone: String?
    ) {
        if (name.trim().isEmpty()) {
            emitToast("Escribe un nombre para el canal.")
            return
        }
        val profile = _userProfile.value
        viewModelScope.launch {
            val id = repository.createChannel(
                name = name,
                description = description,
                isPrivate = isPrivate,
                pinCode = if (isPrivate) pinCode else null,
                contactPhone = contactPhone,
                selfName = profile.displayName,
                selfPhone = profile.phoneNumber
            )
            if (isPrivate) {
                _unlockedPrivateIds.update { it + id }
            }
            _homeTab.value = if (!contactPhone.isNullOrBlank()) HomeTab.CHATS else HomeTab.CANALES
            enterRoom(id, startInChat = false)
            emitToast(if (isPrivate) "Canal privado creado" else "Canal público creado")
        }
    }

    fun deleteChannel(channel: ChannelEntity) {
        viewModelScope.launch {
            if (_activeChannelId.value == channel.id) {
                exitRoomToHome()
                _activeChannelId.value = null
            }
            repository.deleteChannel(channel.id)
            emitToast("Canal eliminado")
        }
    }

    fun addContact(displayName: String, phoneNumber: String, alias: String, openChannelImmediately: Boolean) {
        val cleanPhone = phoneNumber.trim()
        if (cleanPhone.replace(Regex("\\D"), "").length < 6) {
            emitToast("Ingresa un número de teléfono válido.")
            return
        }
        val url = CloudflareConfig.activeBaseUrl()
        val token = prefs.loadAuthToken()
        viewModelScope.launch {
            if (url.isNotBlank() && token.isNotBlank()) {
                val lookup = cloudClient.lookupUserByPhone(url, token, androidId, cleanPhone)
                if (lookup.isSuccess) {
                    val found = lookup.getOrNull()
                    if (found == null) {
                        _pendingInviteContact.value = PendingInviteContact(
                            displayName = displayName.trim(),
                            phoneNumber = cleanPhone,
                            alias = alias.trim(),
                            openChannelImmediately = openChannelImmediately,
                            canSaveAnyway = true
                        )
                        return@launch
                    } else {
                        val effectiveName = displayName.trim().ifEmpty { found.displayName.ifEmpty { found.username } }
                        saveAndOptionallyOpenContact(
                            displayName = effectiveName,
                            cleanPhone = found.phoneRaw.ifBlank { cleanPhone },
                            alias = alias.trim().ifEmpty { found.username },
                            openChannelImmediately = openChannelImmediately
                        )
                        return@launch
                    }
                } else if (lookup.exceptionOrNull() is SessionReplacedException) {
                    forceLogoutForOtherDevice(lookup.exceptionOrNull()?.message)
                    return@launch
                }
            }
            saveAndOptionallyOpenContact(
                displayName = displayName.trim(),
                cleanPhone = cleanPhone,
                alias = alias.trim(),
                openChannelImmediately = openChannelImmediately
            )
        }
    }

    fun dismissPendingInvite() {
        _pendingInviteContact.value = null
    }

    fun confirmSaveInvitedContact() {
        val pending = _pendingInviteContact.value ?: return
        _pendingInviteContact.value = null
        viewModelScope.launch {
            saveAndOptionallyOpenContact(
                displayName = pending.displayName,
                cleanPhone = pending.phoneNumber,
                alias = pending.alias,
                openChannelImmediately = pending.openChannelImmediately
            )
        }
    }

    private suspend fun saveAndOptionallyOpenContact(
        displayName: String,
        cleanPhone: String,
        alias: String,
        openChannelImmediately: Boolean
    ) {
        val profile = _userProfile.value
        if (openChannelImmediately) {
            _homeTab.value = HomeTab.CHATS
            val channelId = repository.openOrCreateDirectChannelByPhone(
                displayName = displayName,
                rawPhone = cleanPhone,
                selfName = profile.displayName,
                selfPhone = profile.phoneNumber
            )
            enterRoom(channelId, startInChat = true)
            emitToast("Chat privado abierto con $cleanPhone")
        } else {
            repository.addContactAndOptionalChannel(displayName, cleanPhone, alias)
            emitToast("Persona añadida")
        }
    }

    fun openDirectChannel(contact: ContactEntity, startInChat: Boolean = true) {
        val profile = _userProfile.value
        viewModelScope.launch {
            val channelId = repository.openOrCreateDirectChannel(contact, profile.displayName, profile.phoneNumber)
            enterRoom(channelId, startInChat = startInChat)
        }
    }

    fun openDirectChatForMember(member: ChannelMemberEntity) {
        if (member.isSelf) return
        val cleanPhone = member.phoneNumber.trim()
        if (cleanPhone.isEmpty()) {
            emitToast("Este usuario no tiene número de teléfono registrado.")
            return
        }
        val profile = _userProfile.value
        viewModelScope.launch {
            val channelId = repository.openOrCreateDirectChannelForMember(
                rawPhone = cleanPhone,
                selfName = profile.displayName,
                selfPhone = profile.phoneNumber,
                selfDescription = profile.description
            )
            _homeTab.value = HomeTab.CHATS
            enterRoom(channelId, startInChat = true)
        }
    }

    fun saveContactFromActiveDirectChat(displayName: String, alias: String) {
        val currentId = _activeChannelId.value ?: return
        val activeChannel = channels.value.firstOrNull { it.id == currentId } ?: return
        val phone = activeChannel.contactPhone ?: return
        if (displayName.trim().isEmpty()) {
            emitToast("Escribe un nombre para guardar este contacto.")
            return
        }
        viewModelScope.launch {
            repository.saveContactFromDirectChat(
                channelId = currentId,
                rawPhone = phone,
                displayName = displayName,
                alias = alias
            )
            emitToast("Contacto guardado")
        }
    }

    fun deleteContact(contact: ContactEntity) {
        viewModelScope.launch {
            repository.deleteContact(contact.id)
            emitToast("Contacto eliminado")
        }
    }

    fun toggleMicTest() {
        if (_isMicTesting.value) {
            stopMicTest()
            return
        }
        stopPlayback()
        if (_transmissionState.value.isTransmitting) cancelTransmission()
        audioEngine.startLiveStream(_userProfile.value.micSettings)
            .onSuccess {
                _isMicTesting.value = true
                micTestJob?.cancel()
                micTestJob = viewModelScope.launch {
                    while (_isMicTesting.value) {
                        _micTestLevel.value = audioEngine.sampleAmplitudeNormalized()
                        delay(70L)
                    }
                }
            }
            .onFailure {
                emitToast("No se pudo iniciar la prueba de micrófono. Verifica el permiso.")
            }
    }

    fun stopMicTest() {
        micTestJob?.cancel()
        micTestJob = null
        if (_isMicTesting.value) {
            audioEngine.stopLiveStream()
        }
        _isMicTesting.value = false
        _micTestLevel.value = 0f
    }

    fun startTransmission() {
        if (_transmissionState.value.isTransmitting) return
        stopMicTest()
        val channelId = _activeChannelId.value
        val activeChannel = channels.value.firstOrNull { it.id == channelId }
        if (channelId == null || activeChannel == null) {
            emitToast("Entra a un canal o chat primero.")
            return
        }
        stopPlayback()
        audioEngine.playTxStartBeep(_userProfile.value.notificationTone)

        val saveToDevice = activeChannel.saveAudioEnabled
        val micSettings = _userProfile.value.micSettings
        val startResult = if (saveToDevice) {
            audioEngine.startRecording(micSettings).map { Unit }
        } else {
            audioEngine.startLiveStream(micSettings)
        }

        startResult.onSuccess {
            _transmissionState.value = TransmissionState(
                isTransmitting = true,
                isSavingToDevice = saveToDevice,
                elapsedMs = 0L
            )
            startTxTimerLoop()
        }.onFailure {
            emitToast("No se pudo iniciar el micrófono. Verifica el permiso.")
        }
    }

    fun stopAndFinishTransmission() {
        val currentTx = _transmissionState.value
        if (!currentTx.isTransmitting) return
        txTimerJob?.cancel()
        txTimerJob = null

        val channelId = _activeChannelId.value
        val activeChannel = channels.value.firstOrNull { it.id == channelId }
        val wasSaving = currentTx.isSavingToDevice

        if (!wasSaving) {
            val elapsedMs = audioEngine.stopLiveStream()
            _transmissionState.value = TransmissionState()
            if (elapsedMs >= 300L) {
                audioEngine.playRogerBeep(_userProfile.value.notificationTone)
            }
            return
        }

        val recorded = audioEngine.stopRecording()
        _transmissionState.value = TransmissionState()

        if (recorded != null) {
            audioEngine.playRogerBeep(_userProfile.value.notificationTone)
        }

        if (recorded == null) {
            emitToast("Audio muy corto. Habla al menos 1 segundo.")
            return
        }
        if (channelId == null || activeChannel == null) return

        val profile = _userProfile.value
        val senderPhone = profile.phoneNumber.ifBlank { "Sin número" }
        viewModelScope.launch {
            repository.sendVoiceMessage(
                channelId = channelId,
                senderName = profile.displayName,
                senderPhone = senderPhone,
                audioFilePath = recorded.filePath,
                durationMs = recorded.durationMs
            )
            emitToast("Audio guardado (${RadioRepository.formatDurationSeconds(recorded.durationMs / 1000L)})")
            val url = CloudflareConfig.activeBaseUrl()
            val token = prefs.loadAuthToken()
            if (_serverStatus.value == ServerConnectionStatus.CONNECTED && url.isNotBlank() && token.isNotBlank()) {
                syncChannelWithServer(channelId)
                val audioFile = File(recorded.filePath)
                if (audioFile.exists()) {
                    cloudClient.uploadMediaFile(
                        rawBaseUrl = url,
                        token = token,
                        androidId = androidId,
                        file = audioFile,
                        displayName = audioFile.name,
                        mimeType = "audio/mp4"
                    ).onSuccess { uploaded ->
                        cloudClient.sendMessage(
                            rawBaseUrl = url,
                            token = token,
                            androidId = androidId,
                            channelId = activeChannel.code,
                            type = "VOICE",
                            textContent = "",
                            mediaKey = uploaded.mediaKey,
                            mediaName = uploaded.fileName,
                            mediaMime = uploaded.mimeType,
                            mediaSize = uploaded.sizeBytes,
                            audioDurationMs = recorded.durationMs
                        ).onFailure { err ->
                            if (err is SessionReplacedException) forceLogoutForOtherDevice(err.message)
                        }
                    }.onFailure { err ->
                        if (err is SessionReplacedException) {
                            forceLogoutForOtherDevice(err.message)
                        } else {
                            emitToast(err.message ?: "No se pudo enviar el audio al servidor.")
                        }
                    }
                }
            }
        }
    }

    fun cancelTransmission() {
        txTimerJob?.cancel()
        txTimerJob = null
        if (_transmissionState.value.isSavingToDevice) {
            audioEngine.cancelRecording()
        } else {
            audioEngine.stopLiveStream()
        }
        _transmissionState.value = TransmissionState()
    }

    private fun startTxTimerLoop() {
        txTimerJob?.cancel()
        txTimerJob = viewModelScope.launch {
            while (_transmissionState.value.isTransmitting) {
                _transmissionState.update { it.copy(elapsedMs = audioEngine.getTransmissionElapsedMs()) }
                delay(200L)
            }
        }
    }

    fun togglePlayVoiceMessage(message: MessageEntity) {
        val path = message.attachmentPath
        if (path.isNullOrBlank()) {
            emitToast("Audio no disponible.")
            return
        }
        if (_playbackState.value.playingMessageId == message.id) {
            stopPlayback()
            return
        }
        if (_transmissionState.value.isTransmitting) {
            cancelTransmission()
        }
        val micSettings = _userProfile.value.micSettings
        audioEngine.playAudio(
            messageId = message.id,
            filePath = path,
            voiceFilter = micSettings.voiceFilter,
            filterIntensity = micSettings.filterIntensity,
            onPrepared = { duration ->
                _playbackState.value = PlaybackState(
                    playingMessageId = message.id,
                    positionMs = 0,
                    durationMs = duration.coerceAtLeast(message.audioDurationMs.toInt())
                )
                startPlaybackProgressLoop(message.id)
            },
            onCompleted = {
                playbackProgressJob?.cancel()
                _playbackState.value = PlaybackState()
            },
            onError = { msg ->
                playbackProgressJob?.cancel()
                _playbackState.value = PlaybackState()
                emitToast(msg)
            }
        )
    }

    private fun startPlaybackProgressLoop(messageId: Long) {
        playbackProgressJob?.cancel()
        playbackProgressJob = viewModelScope.launch {
            while (_playbackState.value.playingMessageId == messageId) {
                val pos = audioEngine.getPlaybackPositionMs()
                val dur = audioEngine.getPlaybackDurationMs()
                if (dur > 0) {
                    _playbackState.update {
                        it.copy(positionMs = pos, durationMs = dur)
                    }
                }
                delay(80L)
            }
        }
    }

    fun stopPlayback() {
        playbackProgressJob?.cancel()
        playbackProgressJob = null
        audioEngine.stopPlayback()
        _playbackState.value = PlaybackState()
    }

    fun sendTextMessage(text: String) {
        val channelId = _activeChannelId.value ?: return
        if (text.isBlank()) return
        val profile = _userProfile.value
        val senderPhone = profile.phoneNumber.ifBlank { "Sin número" }
        viewModelScope.launch {
            repository.sendTextMessage(
                channelId = channelId,
                senderName = profile.displayName,
                senderPhone = senderPhone,
                text = text
            )
            val url = CloudflareConfig.activeBaseUrl()
            val token = prefs.loadAuthToken()
            if (_serverStatus.value == ServerConnectionStatus.CONNECTED && url.isNotBlank() && token.isNotBlank()) {
                val activeCh = channels.value.firstOrNull { it.id == channelId }
                if (activeCh != null) {
                    syncChannelWithServer(channelId)
                    cloudClient.sendMessage(
                        rawBaseUrl = url,
                        token = token,
                        androidId = androidId,
                        channelId = activeCh.code,
                        type = "TEXT",
                        textContent = text
                    ).onFailure { err ->
                        if (err is SessionReplacedException) forceLogoutForOtherDevice(err.message)
                    }
                }
            }
        }
    }

    fun sendToqueToActiveChannel() {
        val channelId = _activeChannelId.value ?: return
        val channel = channels.value.firstOrNull { it.id == channelId } ?: return
        sendToqueToChannel(channel)
    }

    fun sendToqueToContact(contact: ContactEntity) {
        val profile = _userProfile.value
        viewModelScope.launch {
            val channelId = repository.openOrCreateDirectChannel(
                contact = contact,
                selfName = profile.displayName,
                selfPhone = profile.phoneNumber
            )
            val channel = database.channelDao().getChannelById(channelId) ?: return@launch
            sendToqueToChannel(channel)
        }
    }

    fun sendToqueToChannel(channel: ChannelEntity) {
        val profile = _userProfile.value
        val senderPhone = profile.phoneNumber.ifBlank { "Sin número" }
        val targetLabel = channel.contactName?.takeIf { it.isNotBlank() }
            ?: channel.contactPhone?.takeIf { it.isNotBlank() }
            ?: channel.name
        val toqueId = "toque_${System.currentTimeMillis()}"

        // Open outgoing call-style screen immediately with 10s countdown and "Terminar toque"
        outgoingToqueTimerJob?.cancel()
        _outgoingToque.value = OutgoingToqueState(
            id = toqueId,
            channelId = channel.id,
            channelCode = channel.code,
            targetName = targetLabel,
            targetPhone = channel.contactPhone.orEmpty(),
            durationMs = 10_000L
        )
        audioEngine.startOutgoingToqueTone(10_000L)
        outgoingToqueTimerJob = viewModelScope.launch {
            delay(10_000L)
            // After 10 seconds with no acceptance, close silently (never assumes rejection).
            if (_outgoingToque.value?.id == toqueId && _outgoingToque.value?.isAccepted == false) {
                dismissOutgoingToqueSilent()
            }
        }

        viewModelScope.launch {
            repository.sendToqueMessage(
                channelId = channel.id,
                senderName = profile.displayName,
                senderPhone = senderPhone
            )

            val url = CloudflareConfig.activeBaseUrl()
            val token = prefs.loadAuthToken()
            if (_serverStatus.value == ServerConnectionStatus.CONNECTED && url.isNotBlank() && token.isNotBlank()) {
                syncChannelWithServer(channel.id)
                cloudClient.sendMessage(
                    rawBaseUrl = url,
                    token = token,
                    androidId = androidId,
                    channelId = channel.code,
                    type = "TOQUE",
                    textContent = "Te dio un toque"
                ).onFailure { err ->
                    if (err is SessionReplacedException) forceLogoutForOtherDevice(err.message)
                }
                val wsPayload = JSONObject().apply {
                    put("event", "toque")
                    put("id", toqueId)
                    put("channelId", channel.code)
                    put("senderName", profile.displayName)
                    put("senderPhone", senderPhone)
                    put("durationMs", 10_000L)
                    put("createdAt", System.currentTimeMillis())
                }
                runCatching { activeRoomSocket?.send(wsPayload.toString()) }
            }
        }
    }

    fun cancelOutgoingToque() {
        val current = _outgoingToque.value ?: return
        dismissOutgoingToqueSilent()
        if (current.isAccepted) return

        val url = CloudflareConfig.activeBaseUrl()
        val token = prefs.loadAuthToken()
        if (_serverStatus.value == ServerConnectionStatus.CONNECTED && url.isNotBlank() && token.isNotBlank()) {
            val wsPayload = JSONObject().apply {
                put("event", "toque_cancel")
                put("id", current.id)
                put("channelId", current.channelCode)
            }
            runCatching { activeRoomSocket?.send(wsPayload.toString()) }
            viewModelScope.launch {
                cloudClient.sendToqueSignal(
                    rawBaseUrl = url,
                    token = token,
                    androidId = androidId,
                    channelId = current.channelCode,
                    toqueId = current.id,
                    event = "toque_cancel"
                )
            }
        }
    }

    private fun handleOutgoingToqueAccepted(channelCode: String, responderName: String) {
        val current = _outgoingToque.value ?: return
        if (current.channelCode != channelCode && current.channelCode.isNotBlank()) return
        if (current.isAccepted) return

        outgoingToqueTimerJob?.cancel()
        audioEngine.stopOutgoingToqueTone()
        audioEngine.playToqueAcceptedChime()

        val resolvedName = responderName.ifBlank { current.targetName }
        _outgoingToque.value = current.copy(isAccepted = true, responderName = resolvedName)

        // Hold the flashy acceptance animation briefly, then open the chat automatically
        outgoingToqueTimerJob = viewModelScope.launch {
            delay(2_200L)
            if (_outgoingToque.value?.id == current.id) {
                openAcceptedOutgoingToqueChat()
            }
        }
    }

    fun openAcceptedOutgoingToqueChat() {
        val current = _outgoingToque.value ?: return
        dismissOutgoingToqueSilent()
        viewModelScope.launch {
            val channel = database.channelDao().getChannelById(current.channelId)
            if (channel != null) {
                requestOpenChannel(channel, startInChat = true)
            }
        }
    }

    private fun dismissOutgoingToqueSilent() {
        outgoingToqueTimerJob?.cancel()
        outgoingToqueTimerJob = null
        audioEngine.stopOutgoingToqueTone()
        _outgoingToque.value = null
    }

    private fun triggerIncomingToque(alert: IncomingToqueAlert) {
        toqueTimerJob?.cancel()
        _incomingToque.value = alert
        audioEngine.startToqueRingtone(alert.durationMs)
        toqueTimerJob = viewModelScope.launch {
            delay(alert.durationMs)
            // After 10 seconds with no response, stop ringing silently and log as a missed toque.
            if (_incomingToque.value?.id == alert.id) {
                dismissIncomingToqueSilent()
                recordMissedToqueEvent(alert)
            }
        }
    }

    fun acceptIncomingToque() {
        val alert = _incomingToque.value ?: return
        dismissIncomingToqueSilent()
        val profile = _userProfile.value

        val url = CloudflareConfig.activeBaseUrl()
        val token = prefs.loadAuthToken()
        if (_serverStatus.value == ServerConnectionStatus.CONNECTED && url.isNotBlank() && token.isNotBlank()) {
            val wsPayload = JSONObject().apply {
                put("event", "toque_accepted")
                put("id", alert.id)
                put("channelId", alert.channelCode)
                put("responderName", profile.displayName)
                put("responderPhone", profile.phoneNumber)
            }
            runCatching { activeRoomSocket?.send(wsPayload.toString()) }
            viewModelScope.launch {
                cloudClient.sendToqueSignal(
                    rawBaseUrl = url,
                    token = token,
                    androidId = androidId,
                    channelId = alert.channelCode,
                    toqueId = alert.id,
                    event = "toque_accepted"
                )
            }
        }

        viewModelScope.launch {
            val targetChannelId = alert.localChannelId
                ?: channels.value.firstOrNull { it.code == alert.channelCode }?.id
                ?: if (alert.senderPhone.isNotBlank()) {
                    repository.openOrCreateDirectChannelByPhone(
                        displayName = alert.senderName.ifBlank { alert.senderPhone },
                        rawPhone = alert.senderPhone,
                        selfName = profile.displayName,
                        selfPhone = profile.phoneNumber
                    )
                } else {
                    null
                }

            val channel = targetChannelId?.let { database.channelDao().getChannelById(it) }
            if (channel != null) {
                clearPendingEventsForChannel(channel.id)
                requestOpenChannel(channel, startInChat = true)
            }
        }
    }

    fun declineIncomingToque() {
        // Intentionally silent toward the sender: stops ringing locally and sends nothing back.
        dismissIncomingToqueSilent()
    }

    private fun dismissIncomingToqueSilent() {
        toqueTimerJob?.cancel()
        toqueTimerJob = null
        audioEngine.stopToqueRingtone()
        _incomingToque.value = null
    }

    private fun recordMissedToqueEvent(alert: IncomingToqueAlert) {
        val localId = alert.localChannelId ?: channels.value.firstOrNull { it.code == alert.channelCode }?.id ?: -1L
        addPendingEvent(
            PendingEvent(
                id = "missed_${alert.id}",
                type = PendingEventType.MISSED_TOQUE,
                channelId = localId,
                channelCode = alert.channelCode,
                title = alert.senderName.ifBlank { alert.senderPhone.ifBlank { "Usuario" } },
                subtitle = "Toque perdido",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    private fun addPendingEvent(event: PendingEvent) {
        _pendingEvents.update { current ->
            val updated = (listOf(event) + current.filterNot { it.id == event.id })
                .sortedByDescending { it.createdAt }
                .take(40)
            prefs.savePendingEvents(updated)
            updated
        }
    }

    fun openPendingEvent(event: PendingEvent) {
        _pendingEvents.update { current ->
            val updated = current.filterNot { it.id == event.id }
            prefs.savePendingEvents(updated)
            updated
        }
        viewModelScope.launch {
            val channel = channels.value.firstOrNull { it.id == event.channelId }
                ?: channels.value.firstOrNull { it.code == event.channelCode }
                ?: if (event.channelId > 0) database.channelDao().getChannelById(event.channelId) else null
            if (channel != null) {
                requestOpenChannel(channel, startInChat = true)
            } else {
                emitToast("Este evento ya no está disponible.")
            }
        }
    }

    private fun clearPendingEventsForChannel(channelId: Long) {
        _pendingEvents.update { current ->
            val updated = current.filterNot { it.channelId == channelId }
            if (updated.size != current.size) {
                prefs.savePendingEvents(updated)
            }
            updated
        }
    }

    fun clearAllPendingEvents() {
        _pendingEvents.value = emptyList()
        prefs.savePendingEvents(emptyList())
    }

    fun attachUriToActiveChannel(uri: Uri, caption: String, forceImage: Boolean) {
        val channelId = _activeChannelId.value
        if (channelId == null) {
            emitToast("Entra a un canal o chat primero.")
            return
        }
        val profile = _userProfile.value
        val senderPhone = profile.phoneNumber.ifBlank { "Sin número" }
        viewModelScope.launch {
            val result = repository.copyAndSendAttachment(
                channelId = channelId,
                senderName = profile.displayName,
                senderPhone = senderPhone,
                sourceUri = uri,
                caption = caption,
                forceImage = forceImage
            )
            result.onSuccess { copied ->
                emitToast(if (copied.isImage) "Foto enviada" else "Archivo enviado: ${copied.displayName}")
                val url = CloudflareConfig.activeBaseUrl()
                val token = prefs.loadAuthToken()
                val activeCh = channels.value.firstOrNull { it.id == channelId }
                if (_serverStatus.value == ServerConnectionStatus.CONNECTED &&
                    url.isNotBlank() &&
                    token.isNotBlank() &&
                    activeCh != null
                ) {
                    syncChannelWithServer(channelId)
                    cloudClient.uploadMediaFile(
                        rawBaseUrl = url,
                        token = token,
                        androidId = androidId,
                        file = File(copied.absolutePath),
                        displayName = copied.displayName,
                        mimeType = copied.mimeType
                    ).onSuccess { uploaded ->
                        cloudClient.sendMessage(
                            rawBaseUrl = url,
                            token = token,
                            androidId = androidId,
                            channelId = activeCh.code,
                            type = if (copied.isImage) "IMAGE" else "FILE",
                            textContent = caption,
                            mediaKey = uploaded.mediaKey,
                            mediaName = uploaded.fileName,
                            mediaMime = uploaded.mimeType,
                            mediaSize = uploaded.sizeBytes
                        ).onFailure { err ->
                            if (err is SessionReplacedException) forceLogoutForOtherDevice(err.message)
                        }
                    }.onFailure { err ->
                        if (err is SessionReplacedException) {
                            forceLogoutForOtherDevice(err.message)
                        } else {
                            emitToast(err.message ?: "No se pudo subir al servidor.")
                        }
                    }
                }
            }.onFailure { err ->
                emitToast(err.message ?: "No se pudo adjuntar el archivo.")
            }
        }
    }

    fun editMessage(message: MessageEntity, newText: String) {
        if (!RadioRepository.canModifyMessage(message)) {
            emitToast("Pasaron más de 3 minutos. Ya no se puede editar este mensaje.")
            return
        }
        viewModelScope.launch {
            val updated = repository.editTextMessage(message.id, newText)
            if (updated) {
                emitToast("Mensaje editado")
            } else {
                emitToast("No se pudo editar el mensaje (límite de 3 minutos).")
            }
        }
    }

    fun deleteMessage(message: MessageEntity) {
        if (!RadioRepository.canModifyMessage(message)) {
            emitToast("Pasaron más de 3 minutos. Ya no se puede borrar este mensaje.")
            return
        }
        if (_playbackState.value.playingMessageId == message.id) {
            stopPlayback()
        }
        viewModelScope.launch {
            val deleted = repository.deleteMessage(message.id)
            if (deleted) {
                emitToast("Mensaje eliminado")
            } else {
                emitToast("No se pudo borrar el mensaje (límite de 3 minutos).")
            }
        }
    }

    fun updateProfile(
        displayName: String,
        phoneNumber: String,
        avatarKey: String,
        notificationToneKey: String,
        description: String = ""
    ) {
        prefs.saveIdentity(displayName, phoneNumber, avatarKey, notificationToneKey, description)
        val updated = prefs.loadProfile()
        _userProfile.value = updated
        _activeChannelId.value?.let { chId ->
            viewModelScope.launch {
                repository.ensureSelfMember(
                    channelId = chId,
                    selfName = updated.displayName,
                    selfPhone = updated.phoneNumber,
                    selfDescription = updated.description,
                    isAdmin = true
                )
            }
        }
        emitToast("Perfil actualizado")
    }

    fun setProfilePhotoUri(uri: Uri) {
        viewModelScope.launch {
            repository.saveProfileAvatarPhoto(uri)
                .onSuccess { savedPath ->
                    prefs.saveAvatarPhotoPath(savedPath)
                    _userProfile.value = prefs.loadProfile()
                    emitToast("Foto de perfil actualizada")
                }
                .onFailure { err ->
                    emitToast(err.message ?: "No se pudo guardar la foto.")
                }
        }
    }

    fun clearProfilePhoto() {
        val current = _userProfile.value.avatarPhotoPath
        viewModelScope.launch {
            repository.clearProfileAvatarPhoto(current)
            prefs.saveAvatarPhotoPath("")
            _userProfile.value = prefs.loadProfile()
            emitToast("Usando icono de usuario")
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.saveThemeMode(mode)
        _userProfile.value = prefs.loadProfile()
    }

    fun updateMicSettings(settings: MicSettings) {
        prefs.saveMicSettings(settings)
        _userProfile.value = prefs.loadProfile()
    }

    fun previewNotificationTone(toneKey: String) {
        prefs.saveNotificationTone(toneKey)
        _userProfile.value = prefs.loadProfile()
        val tone = NotificationToneOption.fromKey(toneKey)
        audioEngine.playTxStartBeep(tone)
    }

    fun setHoldToTalk(enabled: Boolean) {
        prefs.saveHoldToTalk(enabled)
        _userProfile.value = prefs.loadProfile()
    }

    fun reconnectCloudflareServer(silent: Boolean = false) {
        val normalized = CloudflareConfig.activeBaseUrl()
        if (normalized.isEmpty()) {
            _serverStatus.value = ServerConnectionStatus.UNCONFIGURED
            if (!silent) {
                emitToast("Servidor aún pendiente de desplegar en Cloudflare.")
            }
            return
        }
        syncedChannelCodes.clear()
        _serverStatus.value = ServerConnectionStatus.CONNECTING

        viewModelScope.launch {
            val health = cloudClient.healthCheck(normalized)
            if (health.isFailure || health.getOrDefault(false).not()) {
                _serverStatus.value = ServerConnectionStatus.ERROR
                if (!silent) emitToast("No se pudo conectar al servidor Cloudflare.")
                return@launch
            }
            val token = prefs.loadAuthToken()
            if (token.isNotBlank()) {
                cloudClient.verifySession(normalized, token, androidId).onSuccess {
                    _serverStatus.value = ServerConnectionStatus.CONNECTED
                    syncPendingMessagesFromServer()
                    _activeChannelId.value?.let(::openRoomSocketIfConnected)
                    if (!silent) emitToast("Conectado a FenixTalk Cloudflare (entrega temporal 3 días)")
                }.onFailure { err ->
                    if (err is SessionReplacedException) {
                        forceLogoutForOtherDevice(err.message)
                    } else {
                        _serverStatus.value = ServerConnectionStatus.ERROR
                        if (!silent) emitToast("Servidor disponible. Cierra sesión e inicia de nuevo para sincronizar.")
                    }
                }
            } else {
                _serverStatus.value = ServerConnectionStatus.CONNECTED
                if (!silent) emitToast("Servidor conectado.")
            }
        }
    }

    fun checkForAppUpdates(silent: Boolean = false) {
        if (_updateState.value is UpdateCheckState.Checking) return
        _updateState.value = UpdateCheckState.Checking
        viewModelScope.launch {
            val result = appUpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME)
            _updateState.value = result
            if (!silent) {
                when (result) {
                    is UpdateCheckState.UpdateAvailable -> {
                        emitToast("Nueva versión disponible: v${result.release.versionName}")
                    }
                    is UpdateCheckState.UpToDate -> {
                        emitToast("Ya tienes la última versión (v${result.currentVersion}).")
                    }
                    is UpdateCheckState.NotConfigured -> {
                        emitToast("Falta configurar el repositorio de GitHub para actualizaciones.")
                    }
                    is UpdateCheckState.Error -> {
                        emitToast(result.message)
                    }
                    else -> Unit
                }
            }
        }
    }

    fun syncPendingMessagesFromServer() {
        val url = CloudflareConfig.activeBaseUrl()
        val token = prefs.loadAuthToken()
        if (url.isBlank() || token.isBlank()) return
        viewModelScope.launch {
            cloudClient.fetchPendingMessages(url, token, androidId).onSuccess { pendingList ->
                for (msg in pendingList) {
                    val localChannel = channels.value.firstOrNull { it.code == msg.channelId } ?: continue
                    var localMediaPath: String? = null
                    if (!msg.mediaKey.isNullOrBlank()) {
                        val destDir = File(getApplication<Application>().filesDir, "attachments").apply { mkdirs() }
                        val safeName = (msg.mediaName ?: "archivo").replace(Regex("[^A-Za-z0-9._-]"), "_")
                        val destFile = File(destDir, "${System.currentTimeMillis()}_$safeName")
                        val downloaded = cloudClient.downloadMediaToFile(url, token, androidId, msg.mediaKey, destFile)
                        if (downloaded.isSuccess) {
                            localMediaPath = destFile.absolutePath
                        } else if (downloaded.exceptionOrNull() is SessionReplacedException) {
                            forceLogoutForOtherDevice(downloaded.exceptionOrNull()?.message)
                            return@launch
                        }
                    }
                    repository.insertIncomingMessage(
                        channelId = localChannel.id,
                        senderName = msg.senderName,
                        senderPhone = msg.senderPhone,
                        type = msg.type,
                        textContent = msg.textContent,
                        attachmentPath = localMediaPath,
                        attachmentName = msg.mediaName,
                        attachmentMimeType = msg.mediaMime,
                        attachmentSizeBytes = msg.mediaSize,
                        audioDurationMs = msg.audioDurationMs,
                        createdAt = msg.createdAt
                    )
                    if (msg.type.equals("TOQUE", ignoreCase = true)) {
                        if ((System.currentTimeMillis() - msg.createdAt) in 0L..12_000L) {
                            triggerIncomingToque(
                                IncomingToqueAlert(
                                    id = msg.id,
                                    channelCode = msg.channelId,
                                    localChannelId = localChannel.id,
                                    senderName = msg.senderName,
                                    senderPhone = msg.senderPhone,
                                    durationMs = 10_000L,
                                    receivedAtMs = msg.createdAt
                                )
                            )
                        } else {
                            addPendingEvent(
                                PendingEvent(
                                    id = "missed_${msg.id}",
                                    type = PendingEventType.MISSED_TOQUE,
                                    channelId = localChannel.id,
                                    channelCode = msg.channelId,
                                    title = msg.senderName.ifBlank { msg.senderPhone },
                                    subtitle = "Toque perdido",
                                    createdAt = msg.createdAt
                                )
                            )
                        }
                    } else if (_currentScreen.value != AppScreen.ROOM || _activeChannelId.value != localChannel.id) {
                        val preview = when (msg.type.uppercase()) {
                            "VOICE" -> "Audio pendiente"
                            "IMAGE" -> "Foto recibida"
                            "STICKER" -> "Sticker recibido"
                            "FILE" -> "Archivo: ${msg.mediaName ?: "adjunto"}"
                            else -> msg.textContent.ifBlank { "Mensaje pendiente" }
                        }
                        addPendingEvent(
                            PendingEvent(
                                id = "chat_${msg.id}",
                                type = PendingEventType.PENDING_CHAT,
                                channelId = localChannel.id,
                                channelCode = msg.channelId,
                                title = if (localChannel.isDirectChat) msg.senderName.ifBlank { localChannel.name } else localChannel.name,
                                subtitle = preview,
                                createdAt = msg.createdAt
                            )
                        )
                    }
                    cloudClient.acknowledgeMessageDelivered(url, token, androidId, msg.id).onFailure { err ->
                        if (err is SessionReplacedException) {
                            forceLogoutForOtherDevice(err.message)
                            return@launch
                        }
                    }
                }
            }.onFailure { err ->
                if (err is SessionReplacedException) {
                    forceLogoutForOtherDevice(err.message)
                }
            }
        }
    }

    private suspend fun syncChannelWithServer(channelId: Long, force: Boolean = false) {
        val url = CloudflareConfig.activeBaseUrl()
        val token = prefs.loadAuthToken()
        if (_serverStatus.value != ServerConnectionStatus.CONNECTED || url.isBlank() || token.isBlank()) return
        val channel = database.channelDao().getChannelById(channelId) ?: return
        if (!force && syncedChannelCodes.contains(channel.code)) return
        val members = database.channelMemberDao().observeMembersForChannel(channelId).first()
        val memberPhones = buildList {
            addAll(members.mapNotNull { it.phoneNumber.trim().takeIf { p -> p.isNotEmpty() } })
            channel.contactPhone?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
            _userProfile.value.phoneNumber.trim().takeIf { it.isNotEmpty() }?.let(::add)
        }.distinct()
        cloudClient.syncChannel(
            rawBaseUrl = url,
            token = token,
            androidId = androidId,
            channelId = channel.code,
            code = channel.code,
            name = channel.name,
            description = channel.description,
            iconKey = channel.iconKey,
            isPrivate = channel.isPrivate,
            isDirect = channel.isDirectChat,
            memberPhones = memberPhones
        ).onSuccess {
            syncedChannelCodes.add(channel.code)
        }.onFailure { err ->
            if (err is SessionReplacedException) {
                forceLogoutForOtherDevice(err.message)
            }
        }
    }

    private fun openRoomSocketIfConnected(channelId: Long) {
        closeRoomSocket()
        val url = CloudflareConfig.activeBaseUrl()
        val token = prefs.loadAuthToken()
        if (_serverStatus.value != ServerConnectionStatus.CONNECTED || url.isBlank() || token.isBlank()) return

        viewModelScope.launch {
            syncChannelWithServer(channelId)
            if (!_authState.value.isAuthenticated || _activeChannelId.value != channelId || _currentScreen.value == AppScreen.HOME) {
                return@launch
            }
            val channel = database.channelDao().getChannelById(channelId) ?: return@launch
            closeRoomSocket()
            activeRoomSocket = cloudClient.openChannelWebSocket(
                rawBaseUrl = url,
                token = token,
                androidId = androidId,
                channelId = channel.code,
                onTextMessage = { raw ->
                    runCatching {
                        val json = JSONObject(raw)
                        when (json.optString("event")) {
                            "new_message" -> syncPendingMessagesFromServer()
                            "toque" -> {
                                val senderPhone = json.optString("senderPhone")
                                val myPhoneNorm = _userProfile.value.phoneNumber.replace(Regex("\\D"), "")
                                val senderPhoneNorm = senderPhone.replace(Regex("\\D"), "")
                                if (myPhoneNorm.isEmpty() || senderPhoneNorm != myPhoneNorm) {
                                    val code = json.optString("channelId", channel.code)
                                    val localId = channels.value.firstOrNull { it.code == code }?.id ?: channelId
                                    val id = json.optString("id").ifBlank { "toque_${System.currentTimeMillis()}" }
                                    val senderName = json.optString("senderName").ifBlank { senderPhone.ifBlank { "Usuario" } }
                                    val duration = json.optLong("durationMs", 10_000L).coerceIn(1_000L, 10_000L)
                                    triggerIncomingToque(
                                        IncomingToqueAlert(
                                            id = id,
                                            channelCode = code,
                                            localChannelId = localId,
                                            senderName = senderName,
                                            senderPhone = senderPhone,
                                            durationMs = duration
                                        )
                                    )
                                }
                            }
                            "toque_accepted" -> {
                                val code = json.optString("channelId", channel.code)
                                val responderName = json.optString("responderName")
                                val responderPhone = json.optString("responderPhone")
                                val myPhoneNorm = _userProfile.value.phoneNumber.replace(Regex("\\D"), "")
                                val responderPhoneNorm = responderPhone.replace(Regex("\\D"), "")
                                if (myPhoneNorm.isEmpty() || responderPhoneNorm != myPhoneNorm) {
                                    handleOutgoingToqueAccepted(code, responderName)
                                }
                            }
                            "toque_cancel" -> {
                                val cancelledId = json.optString("id")
                                val active = _incomingToque.value
                                if (active != null && (cancelledId.isBlank() || active.id == cancelledId)) {
                                    dismissIncomingToqueSilent()
                                    recordMissedToqueEvent(active)
                                }
                            }
                            "session_replaced" -> {
                                val targetPhone = json.optString("phone").replace(Regex("\\D"), "")
                                val myPhone = _userProfile.value.phoneNumber.replace(Regex("\\D"), "")
                                if (targetPhone.isEmpty() || targetPhone == myPhone) {
                                    forceLogoutForOtherDevice()
                                }
                            }
                        }
                    }
                },
                onClosed = {
                    activeRoomSocket = null
                }
            )
        }
    }

    private fun closeRoomSocket() {
        activeRoomSocket?.close(1000, "Saliendo")
        activeRoomSocket = null
    }

    fun deleteAccountAndReset() {
        stopMicTest()
        cancelTransmission()
        stopPlayback()
        dismissIncomingToqueSilent()
        dismissOutgoingToqueSilent()
        closeRoomSocket()
        syncedChannelCodes.clear()
        viewModelScope.launch {
            repository.wipeAllDataAndReseed(database)
            prefs.clearAll()
            _pendingEvents.value = emptyList()
            _unlockedPrivateIds.value = emptySet()
            _activeChannelId.value = null
            _serverUrl.value = CloudflareConfig.SERVER_URL
            _serverStatus.value = if (CloudflareConfig.isConfigured()) {
                ServerConnectionStatus.CONNECTING
            } else {
                ServerConnectionStatus.UNCONFIGURED
            }
            _currentScreen.value = AppScreen.HOME
            _homeTab.value = HomeTab.CANALES
            _roomMode.value = RoomMode.RADIO
            _userProfile.value = prefs.loadProfile()
            _authState.value = AuthUiState(
                isAuthenticated = false,
                username = "",
                androidIdPreview = androidId.takeLast(6).uppercase()
            )
            emitToast("Cuenta y datos locales eliminados")
        }
    }

    fun openAdminPortal() {
        adminSessionToken = null
        _adminPortalState.value = AdminPortalState(isVisible = true)
        val url = CloudflareConfig.activeBaseUrl()
        if (url.isNotBlank()) {
            viewModelScope.launch {
                cloudClient.fetchAdminBootstrapStatus(url).onSuccess { hasAdmins ->
                    _adminPortalState.update { it.copy(hasServerAdmins = hasAdmins) }
                }
            }
        }
    }

    fun closeAdminPortal() {
        adminSessionToken = null
        _adminPortalState.value = AdminPortalState()
    }

    fun clearAdminMessages() {
        _adminPortalState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun loginAdmin(rawUsername: String, password: String) {
        val username = rawUsername.trim().lowercase()
        if (username.isBlank() || password.isBlank()) {
            _adminPortalState.update {
                it.copy(errorMessage = "Ingresa usuario y contraseña de administrador.")
            }
            return
        }
        val url = CloudflareConfig.activeBaseUrl()
        _adminPortalState.update {
            it.copy(isLoading = true, errorMessage = null, successMessage = null)
        }
        viewModelScope.launch {
            val statusResult = if (url.isNotBlank()) {
                cloudClient.fetchAdminBootstrapStatus(url)
            } else {
                Result.failure(IllegalStateException("Servidor no configurado."))
            }

            if (statusResult.isSuccess && statusResult.getOrDefault(false)) {
                // Server already has real admins: strictly reject local fallback.
                cloudClient.adminLogin(url, username, password).onSuccess { auth ->
                    adminSessionToken = auth.token
                    _adminPortalState.update {
                        it.copy(
                            isAuthenticated = true,
                            isTempLocalMode = false,
                            isLoading = false,
                            hasServerAdmins = true,
                            adminUsername = auth.admin.username.ifBlank { username },
                            errorMessage = null,
                            successMessage = null
                        )
                    }
                    refreshServerAdmins()
                    refreshAdminOverview()
                }.onFailure { err ->
                    _adminPortalState.update {
                        it.copy(
                            isLoading = false,
                            hasServerAdmins = true,
                            errorMessage = err.message ?: "Credenciales de administrador incorrectas."
                        )
                    }
                }
                return@launch
            }

            // Bootstrap only: no server admins exist yet (or server status unavailable).
            // This temporary local check can be removed cleanly once server admins are registered.
            val isTempLocalAdmin = withContext(Dispatchers.Default) {
                DeviceIdentity.verifyTempLocalAdminCredentials(username, password)
            }
            if (isTempLocalAdmin) {
                adminSessionToken = null
                _adminPortalState.update {
                    it.copy(
                        isAuthenticated = true,
                        isTempLocalMode = true,
                        isLoading = false,
                        hasServerAdmins = false,
                        adminUsername = DeviceIdentity.TEMP_LOCAL_ADMIN_USERNAME,
                        adminsList = emptyList(),
                        errorMessage = null,
                        successMessage = null
                    )
                }
            } else {
                _adminPortalState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Credenciales de administrador incorrectas."
                    )
                }
            }
        }
    }

    fun registerServerAdmin(
        rawUsername: String,
        password: String,
        confirmPassword: String,
        displayName: String,
        phoneNumber: String
    ) {
        val username = rawUsername.trim().lowercase()
        val phone = phoneNumber.trim()
        val usernameRegex = Regex("^[a-z0-9._-]{3,32}$")
        if (!usernameRegex.matches(username)) {
            _adminPortalState.update {
                it.copy(errorMessage = "El usuario debe tener entre 3 y 32 caracteres (letras, números, . _ -).")
            }
            return
        }
        if (password.length < 6 || password.length > 128) {
            _adminPortalState.update {
                it.copy(errorMessage = "La contraseña debe tener entre 6 y 128 caracteres.")
            }
            return
        }
        if (password != confirmPassword) {
            _adminPortalState.update {
                it.copy(errorMessage = "Las contraseñas no coinciden.")
            }
            return
        }
        if (phone.isNotBlank() && phone.replace(Regex("\\D"), "").length < 6) {
            _adminPortalState.update {
                it.copy(errorMessage = "Si ingresas un teléfono, debe tener al menos 6 dígitos.")
            }
            return
        }

        val url = CloudflareConfig.activeBaseUrl()
        if (url.isBlank()) {
            _adminPortalState.update {
                it.copy(errorMessage = "No hay URL de servidor configurada.")
            }
            return
        }

        _adminPortalState.update {
            it.copy(isLoading = true, errorMessage = null, successMessage = null)
        }
        viewModelScope.launch {
            cloudClient.registerServerAdmin(
                rawBaseUrl = url,
                adminToken = adminSessionToken,
                username = username,
                password = password,
                confirmPassword = confirmPassword,
                displayName = displayName.trim(),
                phoneNumber = phone
            ).onSuccess { result ->
                if (result.bootstrappedFirstAdmin && !result.token.isNullOrBlank()) {
                    adminSessionToken = result.token
                    _adminPortalState.update {
                        it.copy(
                            isLoading = false,
                            isTempLocalMode = false,
                            hasServerAdmins = true,
                            adminUsername = result.admin.username.ifBlank { username },
                            successMessage = "Administrador @${result.admin.username} registrado. Acceso local deshabilitado."
                        )
                    }
                } else {
                    _adminPortalState.update {
                        it.copy(
                            isLoading = false,
                            hasServerAdmins = true,
                            successMessage = "Administrador @${result.admin.username} registrado en el servidor."
                        )
                    }
                }
                refreshServerAdmins()
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "No se pudo registrar el administrador."
                    )
                }
            }
        }
    }

    fun refreshServerAdmins() {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        if (url.isBlank()) return
        viewModelScope.launch {
            cloudClient.listServerAdmins(url, token).onSuccess { list ->
                _adminPortalState.update { it.copy(adminsList = list) }
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(errorMessage = err.message ?: "No se pudo actualizar la lista de administradores.")
                }
            }
        }
    }

    fun refreshAdminOverview() {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        if (url.isBlank()) return
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            cloudClient.fetchAdminOverview(url, token).onSuccess { overview ->
                _adminPortalState.update { it.copy(overview = overview, isLoading = false) }
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo obtener el estado del servidor.")
                }
            }
            cloudClient.fetchServerTones(url).onSuccess { tones ->
                _adminPortalState.update { it.copy(serverTones = tones) }
                _serverTones.value = tones
            }
        }
    }

    fun refreshAdminUsers() {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        if (url.isBlank()) return
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            cloudClient.fetchAdminUsers(url, token).onSuccess { list ->
                _adminPortalState.update { it.copy(usersList = list, isLoading = false) }
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudieron cargar los usuarios.")
                }
            }
        }
    }

    fun createAdminUser(
        username: String,
        password: String,
        displayName: String,
        phone: String,
        description: String,
        isAdmin: Boolean
    ) {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            cloudClient.createAdminUser(
                rawBaseUrl = url,
                adminToken = token,
                username = username,
                password = password,
                displayName = displayName,
                phoneNumber = phone,
                description = description,
                isAppAdmin = isAdmin
            ).onSuccess {
                _adminPortalState.update {
                    it.copy(isLoading = false, successMessage = "Usuario @${username.trim().lowercase()} creado.")
                }
                refreshAdminUsers()
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo crear el usuario.")
                }
            }
        }
    }

    fun editAdminUser(
        username: String,
        displayName: String,
        phone: String,
        description: String,
        newPassword: String,
        isAdmin: Boolean
    ) {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            cloudClient.updateAdminUser(
                rawBaseUrl = url,
                adminToken = token,
                targetUsername = username,
                displayName = displayName,
                phoneNumber = phone,
                description = description,
                newPassword = newPassword.takeIf { it.isNotBlank() },
                isAppAdmin = isAdmin
            ).onSuccess {
                _adminPortalState.update {
                    it.copy(isLoading = false, successMessage = "Usuario @$username actualizado.")
                }
                refreshAdminUsers()
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo actualizar el usuario.")
                }
            }
        }
    }

    fun toggleBlockAdminUser(user: AdminUserRecord) {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        val nextBlocked = !user.isBlocked
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            cloudClient.updateAdminUser(
                rawBaseUrl = url,
                adminToken = token,
                targetUsername = user.username,
                isBlocked = nextBlocked
            ).onSuccess {
                _adminPortalState.update {
                    it.copy(
                        isLoading = false,
                        successMessage = if (nextBlocked) "Usuario @${user.username} bloqueado." else "Usuario @${user.username} desbloqueado."
                    )
                }
                refreshAdminUsers()
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo cambiar el estado del usuario.")
                }
            }
        }
    }

    fun deleteAdminUser(user: AdminUserRecord) {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            cloudClient.deleteAdminUser(url, token, user.username).onSuccess {
                _adminPortalState.update {
                    it.copy(isLoading = false, successMessage = "Usuario @${user.username} eliminado.")
                }
                refreshAdminUsers()
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo eliminar el usuario.")
                }
            }
        }
    }

    fun refreshAdminChannels() {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        if (url.isBlank()) return
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            cloudClient.fetchAdminChannels(url, token).onSuccess { list ->
                _adminPortalState.update { it.copy(channelsList = list, isLoading = false) }
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudieron cargar los canales.")
                }
            }
        }
    }

    fun toggleAdminChannelPrivate(channel: AdminChannelRecord) {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        val nextPrivate = !channel.isPrivate
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            cloudClient.updateAdminChannel(
                rawBaseUrl = url,
                adminToken = token,
                channelId = channel.id,
                isPrivate = nextPrivate
            ).onSuccess {
                _adminPortalState.update {
                    it.copy(
                        isLoading = false,
                        successMessage = if (nextPrivate) "Canal ${channel.name} ahora es privado." else "Canal ${channel.name} ahora es público."
                    )
                }
                refreshAdminChannels()
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo cambiar la visibilidad del canal.")
                }
            }
        }
    }

    fun toggleAdminChannelBlock(channel: AdminChannelRecord) {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        val nextBlocked = !channel.isBlocked
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            cloudClient.updateAdminChannel(
                rawBaseUrl = url,
                adminToken = token,
                channelId = channel.id,
                isBlocked = nextBlocked
            ).onSuccess {
                _adminPortalState.update {
                    it.copy(
                        isLoading = false,
                        successMessage = if (nextBlocked) "Canal ${channel.name} bloqueado." else "Canal ${channel.name} desbloqueado."
                    )
                }
                refreshAdminChannels()
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo cambiar el estado del canal.")
                }
            }
        }
    }

    fun changeAdminChannelPin(channel: AdminChannelRecord, newPin: String) {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        if (newPin.trim().length < 3) {
            _adminPortalState.update { it.copy(errorMessage = "La clave del canal debe tener al menos 3 caracteres.") }
            return
        }
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            cloudClient.updateAdminChannel(
                rawBaseUrl = url,
                adminToken = token,
                channelId = channel.id,
                isPrivate = true,
                pinCode = newPin.trim()
            ).onSuccess {
                _adminPortalState.update {
                    it.copy(isLoading = false, successMessage = "Contraseña actualizada para ${channel.name}.")
                }
                refreshAdminChannels()
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo cambiar la contraseña del canal.")
                }
            }
        }
    }

    fun deleteAdminChannel(channel: AdminChannelRecord) {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            cloudClient.deleteAdminChannel(url, token, channel.id).onSuccess {
                _adminPortalState.update {
                    it.copy(isLoading = false, successMessage = "Canal ${channel.name} eliminado.")
                }
                refreshAdminChannels()
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo eliminar el canal.")
                }
            }
        }
    }

    fun uploadAdminTone(toneName: String, uri: Uri) {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: run {
            _adminPortalState.update { it.copy(errorMessage = "Inicia sesión con un administrador del servidor.") }
            return
        }
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            val app = getApplication<Application>()
            val prep = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = app.contentResolver.getType(uri) ?: "audio/mpeg"
                    if (!mime.startsWith("audio/")) {
                        error("Selecciona un archivo de audio válido.")
                    }
                    val displayName = resolveUriDisplayName(uri) ?: "tono.mp3"
                    val safeName = displayName.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(80)
                    val tempFile = File(app.cacheDir, "admin_tone_${System.currentTimeMillis()}_$safeName")
                    val maxBytes = 3L * 1024L * 1024L
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        tempFile.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var total = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                total += read
                                if (total > maxBytes) {
                                    tempFile.delete()
                                    error("El tono no puede superar 3 MB.")
                                }
                                output.write(buffer, 0, read)
                            }
                        }
                    } ?: error("No se pudo leer el archivo de audio.")
                    Triple(tempFile, safeName, mime)
                }
            }
            prep.onSuccess { (tempFile, safeName, mime) ->
                try {
                    val effectiveName = toneName.trim().ifBlank { safeName.substringBeforeLast('.') }
                    cloudClient.uploadServerTone(
                        rawBaseUrl = url,
                        adminToken = token,
                        toneName = effectiveName,
                        file = tempFile,
                        fileName = safeName,
                        mimeType = mime
                    ).onSuccess {
                        _adminPortalState.update {
                            it.copy(isLoading = false, successMessage = "Tono \"$effectiveName\" subido al servidor.")
                        }
                        refreshAdminOverview()
                    }.onFailure { err ->
                        _adminPortalState.update {
                            it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo subir el tono.")
                        }
                    }
                } finally {
                    runCatching { tempFile.delete() }
                }
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo preparar el tono.")
                }
            }
        }
    }

    fun deleteAdminTone(tone: ServerToneItem) {
        val url = CloudflareConfig.activeBaseUrl()
        val token = adminSessionToken ?: return
        _adminPortalState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            cloudClient.deleteServerTone(url, token, tone.id).onSuccess {
                _adminPortalState.update {
                    it.copy(isLoading = false, successMessage = "Tono \"${tone.name}\" eliminado.")
                }
                refreshAdminOverview()
            }.onFailure { err ->
                _adminPortalState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "No se pudo eliminar el tono.")
                }
            }
        }
    }

    fun refreshServerTones(silent: Boolean = false) {
        val url = CloudflareConfig.activeBaseUrl()
        if (url.isBlank()) return
        viewModelScope.launch {
            cloudClient.fetchServerTones(url).onSuccess { tones ->
                _serverTones.value = tones
                if (!silent) {
                    emitToast("${tones.size} tonos disponibles en el servidor.")
                }
            }.onFailure {
                if (!silent) emitToast("No se pudieron cargar los tonos del servidor.")
            }
        }
    }

    fun addLocalCustomToneFromUri(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = app.contentResolver.getType(uri) ?: "audio/mpeg"
                    if (!mime.startsWith("audio/")) {
                        error("El archivo seleccionado no es un audio.")
                    }
                    val displayName = resolveUriDisplayName(uri) ?: "Mi tono"
                    val cleanLabel = displayName.substringBeforeLast('.').take(48).ifBlank { "Mi tono" }
                    val ext = displayName.substringAfterLast('.', "mp3").replace(Regex("[^A-Za-z0-9]"), "").take(8).ifBlank { "mp3" }
                    val dir = File(app.filesDir, "custom_tones").apply { mkdirs() }
                    val id = "loc_${System.currentTimeMillis()}"
                    val dest = File(dir, "$id.$ext")
                    val maxBytes = 5L * 1024L * 1024L
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var total = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                total += read
                                if (total > maxBytes) {
                                    dest.delete()
                                    error("El tono propio no puede superar 5 MB.")
                                }
                                output.write(buffer, 0, read)
                            }
                        }
                    } ?: error("No se pudo leer el archivo.")
                    CustomToneRecord(id = id, name = cleanLabel, filePath = dest.absolutePath, isFromServer = false)
                }
            }
            result.onSuccess { record ->
                val updated = listOf(record) + _customTones.value
                _customTones.value = updated
                prefs.saveCustomTones(updated)
                selectCustomTone(record)
                emitToast("Tono propio guardado y activado.")
            }.onFailure { err ->
                emitToast(err.message ?: "No se pudo añadir el tono.")
            }
        }
    }

    fun downloadServerTone(tone: ServerToneItem) {
        val url = CloudflareConfig.activeBaseUrl()
        if (url.isBlank()) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            val dir = File(app.filesDir, "custom_tones").apply { mkdirs() }
            val ext = tone.fileName.substringAfterLast('.', "mp3").replace(Regex("[^A-Za-z0-9]"), "").take(8).ifBlank { "mp3" }
            val safeId = tone.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val dest = File(dir, "srv_${safeId}.$ext")
            cloudClient.downloadServerToneToFile(url, tone.id, dest).onSuccess { savedFile ->
                val record = CustomToneRecord(
                    id = "srv_${tone.id}",
                    name = tone.name,
                    filePath = savedFile.absolutePath,
                    isFromServer = true
                )
                val updated = listOf(record) + _customTones.value.filterNot { it.id == record.id }
                _customTones.value = updated
                prefs.saveCustomTones(updated)
                selectCustomTone(record)
                emitToast("Tono \"${tone.name}\" descargado.")
            }.onFailure { err ->
                emitToast(err.message ?: "No se pudo descargar el tono.")
            }
        }
    }

    fun selectCustomTone(tone: CustomToneRecord) {
        prefs.saveActiveCustomTone(tone.id, tone.filePath)
        _userProfile.value = prefs.loadProfile()
        audioEngine.playToneFilePreview(tone.filePath) { msg ->
            emitToast(msg)
        }
    }

    fun deleteCustomTone(tone: CustomToneRecord) {
        runCatching { File(tone.filePath).delete() }
        val updated = _customTones.value.filterNot { it.id == tone.id }
        _customTones.value = updated
        prefs.saveCustomTones(updated)
        if (_userProfile.value.customToneId == tone.id) {
            prefs.saveNotificationTone(_userProfile.value.notificationToneKey)
            _userProfile.value = prefs.loadProfile()
        }
        emitToast("Tono eliminado.")
    }

    fun refreshStickerPacks(silent: Boolean = false) {
        val url = CloudflareConfig.activeBaseUrl()
        if (url.isBlank()) return
        viewModelScope.launch {
            cloudClient.fetchStickerPacks(url).onSuccess { packs ->
                if (packs.isNotEmpty()) {
                    _stickerPacks.value = packs
                }
            }.onFailure {
                if (!silent) emitToast("Usando paquetes de stickers locales.")
            }
        }
    }

    fun createCustomStickerFromUri(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = app.contentResolver.getType(uri) ?: "image/jpeg"
                    if (!mime.startsWith("image/")) {
                        error("Selecciona una imagen válida para el sticker.")
                    }
                    val dir = File(app.filesDir, "custom_stickers").apply { mkdirs() }
                    val id = "stk_${System.currentTimeMillis()}"
                    val dest = File(dir, "$id.jpg")
                    val maxBytes = 5L * 1024L * 1024L
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var total = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                total += read
                                if (total > maxBytes) {
                                    dest.delete()
                                    error("La imagen del sticker no puede superar 5 MB.")
                                }
                                output.write(buffer, 0, read)
                            }
                        }
                    } ?: error("No se pudo leer la imagen.")
                    CustomStickerRecord(id = id, filePath = dest.absolutePath, label = "Mi sticker")
                }
            }
            result.onSuccess { record ->
                val updated = listOf(record) + _customStickers.value
                _customStickers.value = updated
                prefs.saveCustomStickers(updated)
                emitToast("Sticker propio creado en Mis stickers.")
            }.onFailure { err ->
                emitToast(err.message ?: "No se pudo crear el sticker.")
            }
        }
    }

    fun deleteCustomSticker(record: CustomStickerRecord) {
        runCatching { File(record.filePath).delete() }
        val updated = _customStickers.value.filterNot { it.id == record.id }
        _customStickers.value = updated
        prefs.saveCustomStickers(updated)
        emitToast("Sticker eliminado.")
    }

    fun downloadStickerPack(pack: RemoteStickerPack) {
        val updated = _installedStickerPackIds.value + pack.id
        _installedStickerPackIds.value = updated
        prefs.saveInstalledStickerPackIds(updated)
        emitToast("Paquete \"${pack.name}\" añadido a Mis stickers.")
    }

    fun removeStickerPack(pack: RemoteStickerPack) {
        val updated = _installedStickerPackIds.value - pack.id
        _installedStickerPackIds.value = updated
        prefs.saveInstalledStickerPackIds(updated)
        emitToast("Paquete \"${pack.name}\" quitado.")
    }

    fun sendStickerMessage(stickerCode: String, localPhotoPath: String?) {
        val channelId = _activeChannelId.value ?: return
        val profile = _userProfile.value
        val senderPhone = profile.phoneNumber.ifBlank { "Sin número" }
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            database.messageDao().insertMessage(
                MessageEntity(
                    channelId = channelId,
                    senderName = profile.displayName,
                    senderPhone = senderPhone,
                    isOutgoing = true,
                    type = MessageType.STICKER.name,
                    textContent = stickerCode,
                    attachmentPath = localPhotoPath,
                    attachmentName = if (localPhotoPath != null) "sticker.jpg" else null,
                    attachmentMimeType = if (localPhotoPath != null) "image/jpeg" else null,
                    attachmentSizeBytes = localPhotoPath?.let { runCatching { File(it).length() }.getOrDefault(0L) } ?: 0L,
                    createdAt = now
                )
            )
            database.channelDao().updateLastActivity(channelId, now, "Sticker")

            val url = CloudflareConfig.activeBaseUrl()
            val token = prefs.loadAuthToken()
            val activeCh = channels.value.firstOrNull { it.id == channelId }
            if (_serverStatus.value == ServerConnectionStatus.CONNECTED && url.isNotBlank() && token.isNotBlank() && activeCh != null) {
                syncChannelWithServer(channelId)
                if (!localPhotoPath.isNullOrBlank() && File(localPhotoPath).exists()) {
                    cloudClient.uploadMediaFile(
                        rawBaseUrl = url,
                        token = token,
                        androidId = androidId,
                        file = File(localPhotoPath),
                        displayName = "sticker.jpg",
                        mimeType = "image/jpeg"
                    ).onSuccess { uploaded ->
                        cloudClient.sendMessage(
                            rawBaseUrl = url,
                            token = token,
                            androidId = androidId,
                            channelId = activeCh.code,
                            type = "STICKER",
                            textContent = stickerCode,
                            mediaKey = uploaded.mediaKey,
                            mediaName = uploaded.fileName,
                            mediaMime = uploaded.mimeType,
                            mediaSize = uploaded.sizeBytes
                        ).onFailure { err ->
                            if (err is SessionReplacedException) forceLogoutForOtherDevice(err.message)
                        }
                    }.onFailure { err ->
                        if (err is SessionReplacedException) forceLogoutForOtherDevice(err.message)
                    }
                } else {
                    cloudClient.sendMessage(
                        rawBaseUrl = url,
                        token = token,
                        androidId = androidId,
                        channelId = activeCh.code,
                        type = "STICKER",
                        textContent = stickerCode
                    ).onFailure { err ->
                        if (err is SessionReplacedException) forceLogoutForOtherDevice(err.message)
                    }
                }
            }
        }
    }

    private fun resolveUriDisplayName(uri: Uri): String? {
        return runCatching {
            getApplication<Application>().contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    fun emitToast(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    override fun onCleared() {
        adminSessionToken = null
        stopMicTest()
        toqueTimerJob?.cancel()
        outgoingToqueTimerJob?.cancel()
        txTimerJob?.cancel()
        playbackProgressJob?.cancel()
        closeRoomSocket()
        audioEngine.release()
        super.onCleared()
    }
}
