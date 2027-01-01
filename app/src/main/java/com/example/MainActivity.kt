package com.example

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.MessageEntity
import com.example.ui.components.AddContactDialog
import com.example.ui.components.AddPersonOrChannelSheet
import com.example.ui.components.AttachmentPickerSheet
import com.example.ui.components.ContactNotFoundInviteDialog
import com.example.ui.components.CreateChannelDialog
import com.example.ui.components.DeleteAccountSecurityDialog
import com.example.ui.components.ImageLightboxDialog
import com.example.ui.components.PinUnlockDialog
import com.example.ui.screens.AddChannelMemberDialog
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChannelRoomScreen
import com.example.ui.screens.ChannelSettingsScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.IncomingToqueOverlay
import com.example.ui.screens.MicSettingsScreen
import com.example.ui.screens.OutgoingToqueOverlay
import com.example.ui.screens.UserSettingsScreen
import com.example.ui.theme.FenixTalkTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.FenixTalkViewModel
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FenixTalkRoot()
        }
    }
}

@Composable
fun FenixTalkRoot(viewModel: FenixTalkViewModel = viewModel()) {
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    FenixTalkTheme(themeMode = profile.themeMode) {
        FenixTalkApp(viewModel = viewModel)
    }
}

@Composable
fun FenixTalkApp(viewModel: FenixTalkViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val homeTab by viewModel.homeTab.collectAsStateWithLifecycle()
    val roomMode by viewModel.roomMode.collectAsStateWithLifecycle()
    val channels by viewModel.channels.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val activeChannelId by viewModel.activeChannelId.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val members by viewModel.activeMembers.collectAsStateWithLifecycle()
    val messageCount by viewModel.activeMessageCount.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val transmissionState by viewModel.transmissionState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val pendingPinChannel by viewModel.pendingPinChannel.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val serverUrl by viewModel.serverUrl.collectAsStateWithLifecycle()
    val serverStatus by viewModel.serverStatus.collectAsStateWithLifecycle()
    val isMicTesting by viewModel.isMicTesting.collectAsStateWithLifecycle()
    val micTestLevel by viewModel.micTestLevel.collectAsStateWithLifecycle()
    val incomingToque by viewModel.incomingToque.collectAsStateWithLifecycle()
    val outgoingToque by viewModel.outgoingToque.collectAsStateWithLifecycle()
    val pendingEvents by viewModel.pendingEvents.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val pendingInviteContact by viewModel.pendingInviteContact.collectAsStateWithLifecycle()
    val adminPortalState by viewModel.adminPortalState.collectAsStateWithLifecycle()
    val customTones by viewModel.customTones.collectAsStateWithLifecycle()
    val serverTones by viewModel.serverTones.collectAsStateWithLifecycle()
    val customStickers by viewModel.customStickers.collectAsStateWithLifecycle()
    val stickerPacks by viewModel.stickerPacks.collectAsStateWithLifecycle()
    val installedStickerPackIds by viewModel.installedStickerPackIds.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.verifyActiveCloudSession()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val activeChannel = remember(channels, activeChannelId) {
        channels.firstOrNull { it.id == activeChannelId }
    }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var showAddMenuSheet by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showCreateChannelDialog by remember { mutableStateOf<Boolean?>(null) }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var showAddChannelMemberDialog by remember { mutableStateOf(false) }
    var pickedContactName by remember { mutableStateOf("") }
    var pickedContactPhone by remember { mutableStateOf("") }
    var showDeleteAccountWarning by remember { mutableStateOf(false) }
    var lightboxImagePath by remember { mutableStateOf<String?>(null) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingAdminToneName by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            viewModel.emitToast("Micrófono listo para transmitir en vivo.")
        } else {
            viewModel.emitToast("Se necesita permiso de micrófono para hablar.")
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingPhotoUri
        pendingPhotoUri = null
        if (success && uri != null) {
            viewModel.attachUriToActiveChannel(uri = uri, caption = "", forceImage = true)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachUriToActiveChannel(uri = uri, caption = "", forceImage = true)
        }
    }

    val profilePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setProfilePhotoUri(uri)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachUriToActiveChannel(uri = uri, caption = "", forceImage = false)
        }
    }

    val adminTonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val toneName = pendingAdminToneName
        pendingAdminToneName = ""
        if (uri != null) {
            viewModel.uploadAdminTone(toneName, uri)
        }
    }

    val userTonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.addLocalCustomToneFromUri(uri)
        }
    }

    val customStickerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.createCustomStickerFromUri(uri)
        }
    }

    fun launchCameraPhoto() {
        val tempFile = File(context.cacheDir, "camera_${System.currentTimeMillis()}.jpg")
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
        }.getOrNull()
        if (uri == null) {
            viewModel.emitToast("No se pudo preparar la cámara.")
            return
        }
        pendingPhotoUri = uri
        try {
            takePictureLauncher.launch(uri)
        } catch (_: ActivityNotFoundException) {
            pendingPhotoUri = null
            viewModel.emitToast("No hay una app de cámara disponible.")
        }
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@rememberLauncherForActivityResult
            runCatching {
                val projection = arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                )
                context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                        val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        pickedContactName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                        pickedContactPhone = if (phoneIdx >= 0) cursor.getString(phoneIdx).orEmpty() else ""
                        showAddContactDialog = true
                    }
                }
            }.onFailure {
                viewModel.emitToast("No se pudo leer el contacto seleccionado.")
            }
        }
    }

    fun requestStartTransmission() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        hasMicPermission = granted
        if (granted) {
            viewModel.startTransmission()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun requestToggleMicTest() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        hasMicPermission = granted
        if (granted) {
            viewModel.toggleMicTest()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun launchAgendaPicker() {
        val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
        try {
            contactPickerLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.emitToast("No hay una app de agenda disponible.")
        }
    }

    fun dialPhoneNumber(phone: String) {
        val clean = phone.trim()
        if (clean.isEmpty()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(clean)}"))
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.emitToast("No se pudo abrir el marcador telefónico.")
        }
    }

    fun openExternalUrl(rawUrl: String) {
        val clean = rawUrl.trim()
        if (!clean.startsWith("https://", ignoreCase = true)) {
            viewModel.emitToast("Enlace de actualización no válido.")
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean))
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.emitToast("No hay un navegador disponible para abrir la descarga.")
        }
    }

    fun shareFenixTalkInvite(contactName: String) {
        val myUsername = authState.username.trim().ifEmpty { profile.displayName.trim() }
        val greeting = if (contactName.isNotBlank()) "¡Hola $contactName!" else "¡Hola!"
        val userHandle = if (myUsername.isNotBlank()) "@$myUsername" else ""
        val inviteText = buildString {
            append("$greeting Te invito a usar FenixTalk (walkie-talkie y chat privado).\n\n")
            append("Descarga la app aquí:\n")
            append("https://github.com/cyberworks91/FENIXTALK/releases/latest/download/FenixTalk.apk\n")
            if (userHandle.isNotBlank()) {
                append("\nCuando te registres, contáctame con mi usuario: $userHandle")
            }
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Invitación a FenixTalk")
            putExtra(Intent.EXTRA_TEXT, inviteText)
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, "Enviar invitación"))
        } catch (_: ActivityNotFoundException) {
            viewModel.emitToast("No se encontró una app para compartir la invitación.")
        }
    }

    fun openAttachmentFile(message: MessageEntity) {
        val path = message.attachmentPath ?: return
        val file = File(path)
        if (!file.exists()) {
            viewModel.emitToast("El archivo ya no está disponible en el dispositivo.")
            return
        }
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: return

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, message.attachmentMimeType ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Abrir archivo"))
        } catch (_: ActivityNotFoundException) {
            viewModel.emitToast("No hay una aplicación compatible para abrir este archivo.")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Crossfade(
            targetState = Triple(
                when {
                    adminPortalState.isVisible && adminPortalState.isAuthenticated -> "ADMIN_PANEL"
                    adminPortalState.isVisible -> "ADMIN_LOGIN"
                    !authState.isAuthenticated -> "AUTH"
                    else -> "APP"
                },
                currentScreen,
                activeChannel != null
            ),
            animationSpec = tween(220),
            label = "screen_crossfade"
        ) { (mode, screen, hasRoom) ->
            when {
                mode == "ADMIN_PANEL" -> {
                    AdminPanelScreen(
                        state = adminPortalState,
                        onRegisterServerAdmin = viewModel::registerServerAdmin,
                        onRefreshAdmins = viewModel::refreshServerAdmins,
                        onRefreshOverview = viewModel::refreshAdminOverview,
                        onRefreshUsers = viewModel::refreshAdminUsers,
                        onCreateUser = viewModel::createAdminUser,
                        onEditUser = viewModel::editAdminUser,
                        onToggleBlockUser = viewModel::toggleBlockAdminUser,
                        onDeleteUser = viewModel::deleteAdminUser,
                        onRefreshChannels = viewModel::refreshAdminChannels,
                        onToggleChannelPrivate = viewModel::toggleAdminChannelPrivate,
                        onToggleChannelBlock = viewModel::toggleAdminChannelBlock,
                        onChangeChannelPin = viewModel::changeAdminChannelPin,
                        onDeleteChannel = viewModel::deleteAdminChannel,
                        onUploadToneClick = { toneName ->
                            pendingAdminToneName = toneName
                            adminTonePickerLauncher.launch(arrayOf("audio/*"))
                        },
                        onDeleteTone = viewModel::deleteAdminTone,
                        onClosePanel = viewModel::closeAdminPortal,
                        onClearMessages = viewModel::clearAdminMessages
                    )
                }

                mode == "ADMIN_LOGIN" -> {
                    AdminLoginScreen(
                        state = adminPortalState,
                        onLogin = viewModel::loginAdmin,
                        onBack = viewModel::closeAdminPortal,
                        onClearMessages = viewModel::clearAdminMessages
                    )
                }

                mode == "AUTH" -> {
                    AuthScreen(
                        authState = authState,
                        onRegister = viewModel::registerAccount,
                        onLogin = viewModel::loginAccount,
                        onClearError = viewModel::clearAuthMessages,
                        onOpenAdminLogin = viewModel::openAdminPortal
                    )
                }

                screen == AppScreen.MIC_SETTINGS -> {
                    MicSettingsScreen(
                        micSettings = profile.micSettings,
                        isTesting = isMicTesting,
                        testLevel = micTestLevel,
                        onBack = { viewModel.navigateBack() },
                        onUpdateSettings = viewModel::updateMicSettings,
                        onToggleMicTest = ::requestToggleMicTest
                    )
                }

                screen == AppScreen.USER_SETTINGS -> {
                    UserSettingsScreen(
                        profile = profile,
                        serverUrl = serverUrl,
                        serverStatus = serverStatus,
                        currentVersionName = BuildConfig.VERSION_NAME,
                        updateState = updateState,
                        onBack = { viewModel.navigateBack() },
                        onPickProfilePhoto = {
                            profilePhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearProfilePhoto = viewModel::clearProfilePhoto,
                        onOpenMicSettings = viewModel::openMicSettings,
                        onChangeThemeMode = viewModel::setThemeMode,
                        onReconnectServer = { viewModel.reconnectCloudflareServer() },
                        onCheckUpdates = { viewModel.checkForAppUpdates() },
                        onOpenUpdateUrl = ::openExternalUrl,
                        onPreviewTone = viewModel::previewNotificationTone,
                        onSaveProfile = viewModel::updateProfile,
                        onToggleHoldMode = viewModel::setHoldToTalk,
                        onLogout = viewModel::logoutSession,
                        onDeleteAccountRequest = { showDeleteAccountWarning = true },
                        customTones = customTones,
                        serverTones = serverTones,
                        onRefreshServerTones = { viewModel.refreshServerTones() },
                        onPickCustomTone = { userTonePickerLauncher.launch(arrayOf("audio/*")) },
                        onSelectCustomTone = viewModel::selectCustomTone,
                        onDeleteCustomTone = viewModel::deleteCustomTone,
                        onDownloadServerTone = viewModel::downloadServerTone
                    )
                }

                screen == AppScreen.CHANNEL_SETTINGS && hasRoom && activeChannel != null -> {
                    ChannelSettingsScreen(
                        channel = activeChannel,
                        members = members,
                        savedContacts = contacts,
                        onBack = { viewModel.navigateBack() },
                        onToggleSaveAudio = viewModel::toggleSaveAudioForActiveChannel,
                        onSaveDetails = viewModel::updateActiveChannelDetails,
                        onAddMember = viewModel::addMemberToActiveChannel,
                        onToggleAdmin = viewModel::toggleMemberAdminRole,
                        onRemoveMember = viewModel::removeMemberFromActiveChannel,
                        onLeaveChannel = viewModel::leaveActiveChannel
                    )
                }

                screen == AppScreen.ROOM && hasRoom && activeChannel != null -> {
                    ChannelRoomScreen(
                        channel = activeChannel,
                        roomMode = roomMode,
                        messages = messages,
                        members = members,
                        savedContacts = contacts,
                        messageCount = messageCount,
                        profile = profile,
                        transmissionState = transmissionState,
                        playbackState = playbackState,
                        hasMicPermission = hasMicPermission,
                        onBack = { viewModel.navigateBack() },
                        onToggleRoomMode = viewModel::toggleRoomChatMode,
                        onOpenChannelSettings = viewModel::openChannelSettings,
                        onRequestMicPermission = {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onOpenAttach = { showAttachSheet = true },
                        onAddPersonClick = {
                            showAddChannelMemberDialog = true
                        },
                        onDirectMessageMember = viewModel::openDirectChatForMember,
                        onSaveDirectContact = viewModel::saveContactFromActiveDirectChat,
                        onSendText = viewModel::sendTextMessage,
                        onEditMessage = viewModel::editMessage,
                        onDeleteMessage = viewModel::deleteMessage,
                        onNotify = viewModel::emitToast,
                        onStartTransmission = ::requestStartTransmission,
                        onStopTransmission = viewModel::stopAndFinishTransmission,
                        onCancelTransmission = viewModel::cancelTransmission,
                        onPlayVoice = viewModel::togglePlayVoiceMessage,
                        onImageClick = { path -> lightboxImagePath = path },
                        onOpenFile = ::openAttachmentFile,
                        onSendToque = viewModel::sendToqueToActiveChannel,
                        onDialPhone = ::dialPhoneNumber,
                        pendingEvents = pendingEvents,
                        onOpenPendingEvent = viewModel::openPendingEvent,
                        onClearPendingEvents = viewModel::clearAllPendingEvents,
                        customStickers = customStickers,
                        stickerPacks = stickerPacks,
                        installedStickerPackIds = installedStickerPackIds,
                        onSendSticker = viewModel::sendStickerMessage,
                        onCreateCustomStickerFromPhoto = {
                            customStickerPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onDeleteCustomSticker = viewModel::deleteCustomSticker,
                        onDownloadStickerPack = viewModel::downloadStickerPack,
                        onRemoveStickerPack = viewModel::removeStickerPack
                    )
                }

                else -> {
                    HomeHubScreen(
                        selectedTab = homeTab,
                        channels = channels,
                        contacts = contacts,
                        profile = profile,
                        onSelectTab = viewModel::selectHomeTab,
                        onAddClick = { showAddMenuSheet = true },
                        onOpenChannel = { channel, startInChat ->
                            viewModel.requestOpenChannel(channel, startInChat)
                        },
                        onDeleteChannel = viewModel::deleteChannel,
                        onOpenDirectContact = { contact ->
                            viewModel.openDirectChannel(contact, startInChat = true)
                        },
                        onDeleteContact = viewModel::deleteContact,
                        onAddPersonClick = {
                            pickedContactName = ""
                            pickedContactPhone = ""
                            showAddContactDialog = true
                        },
                        onPickFromAgenda = ::launchAgendaPicker,
                        onCreateChannelClick = { isPrivate -> showCreateChannelDialog = isPrivate },
                        onOpenProfile = viewModel::openUserSettings,
                        onSendToqueToChannel = viewModel::sendToqueToChannel,
                        onSendToqueToContact = viewModel::sendToqueToContact,
                        pendingEvents = pendingEvents,
                        onOpenPendingEvent = viewModel::openPendingEvent,
                        onClearPendingEvents = viewModel::clearAllPendingEvents,
                        isCloudConnected = serverStatus == com.example.data.remote.ServerConnectionStatus.CONNECTED
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 136.dp, start = 16.dp, end = 16.dp)
        )

        AnimatedVisibility(
            visible = incomingToque != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180))
        ) {
            incomingToque?.let { alert ->
                IncomingToqueOverlay(
                    alert = alert,
                    onAccept = viewModel::acceptIncomingToque,
                    onDecline = viewModel::declineIncomingToque
                )
            }
        }

        AnimatedVisibility(
            visible = outgoingToque != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180))
        ) {
            outgoingToque?.let { state ->
                OutgoingToqueOverlay(
                    state = state,
                    onCancel = viewModel::cancelOutgoingToque,
                    onOpenChatNow = viewModel::openAcceptedOutgoingToqueChat
                )
            }
        }
    }

    if (showAddMenuSheet) {
        AddPersonOrChannelSheet(
            onDismiss = { showAddMenuSheet = false },
            onAddPerson = {
                pickedContactName = ""
                pickedContactPhone = ""
                showAddContactDialog = true
            },
            onCreateChannel = { showCreateChannelDialog = false }
        )
    }

    if (showAttachSheet) {
        AttachmentPickerSheet(
            onDismiss = { showAttachSheet = false },
            onTakePhoto = ::launchCameraPhoto,
            onPickImage = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onPickDocument = {
                documentPickerLauncher.launch(
                    arrayOf(
                        "application/pdf",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "application/vnd.ms-excel",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/vnd.ms-powerpoint",
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                        "text/*"
                    )
                )
            },
            onPickAnyFile = {
                documentPickerLauncher.launch(arrayOf("*/*"))
            }
        )
    }

    showCreateChannelDialog?.let { initialPrivate ->
        CreateChannelDialog(
            initialPrivate = initialPrivate,
            onDismiss = { showCreateChannelDialog = null },
            onCreate = { name, desc, isPrivate, pin, phone ->
                viewModel.createChannel(name, desc, isPrivate, pin, phone)
            }
        )
    }

    if (showAddContactDialog) {
        AddContactDialog(
            prefilledName = pickedContactName,
            prefilledPhone = pickedContactPhone,
            onPickFromAgenda = { launchAgendaPicker() },
            onDismiss = { showAddContactDialog = false },
            onSave = { name, phone, alias, openNow ->
                viewModel.addContact(name, phone, alias, openNow)
            }
        )
    }

    if (showAddChannelMemberDialog) {
        AddChannelMemberDialog(
            savedContacts = contacts,
            onDismiss = { showAddChannelMemberDialog = false },
            onAdd = { name, phone ->
                viewModel.addMemberToActiveChannel(name, phone)
                showAddChannelMemberDialog = false
            }
        )
    }

    pendingPinChannel?.let { lockedChannel ->
        PinUnlockDialog(
            channel = lockedChannel,
            errorText = pinError,
            onDismiss = viewModel::dismissPinDialog,
            onConfirm = viewModel::confirmPin
        )
    }

    if (showDeleteAccountWarning) {
        DeleteAccountSecurityDialog(
            onDismiss = { showDeleteAccountWarning = false },
            onConfirmDelete = viewModel::deleteAccountAndReset
        )
    }

    lightboxImagePath?.let { path ->
        ImageLightboxDialog(
            imagePath = path,
            onDismiss = { lightboxImagePath = null }
        )
    }

    pendingInviteContact?.let { invite ->
        ContactNotFoundInviteDialog(
            displayName = invite.displayName,
            phoneNumber = invite.phoneNumber,
            myUsername = authState.username.ifBlank { profile.displayName },
            canSaveAnyway = invite.canSaveAnyway,
            onSendInvite = {
                shareFenixTalkInvite(invite.displayName)
                viewModel.dismissPendingInvite()
            },
            onSaveAnyway = viewModel::confirmSaveInvitedContact,
            onDismiss = viewModel::dismissPendingInvite
        )
    }
}
