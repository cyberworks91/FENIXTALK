package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelMemberEntity
import com.example.data.local.ContactEntity
import com.example.data.local.CustomStickerRecord
import com.example.data.local.MessageEntity
import com.example.data.local.PendingEvent
import com.example.data.local.UserProfile
import com.example.data.remote.RemoteStickerPack
import com.example.ui.components.NotificationBellMenu
import com.example.data.repository.RadioRepository
import com.example.ui.components.BottomPttDock
import com.example.ui.components.DirectChatComposer
import com.example.ui.components.DirectParticipantsStage
import com.example.ui.components.EditMessageDialog
import com.example.ui.components.EmojiStickerSheet
import com.example.ui.components.MemberInfoSheet
import com.example.ui.components.MessageActionsSheet
import com.example.ui.components.MessageBubble
import com.example.ui.components.SaveDirectContactDialog
import com.example.ui.components.SpeakingAvatarBubble
import com.example.ui.components.avatarIconFor
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LcdAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PrivateCyan
import com.example.ui.theme.PrivateCyanDim
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.RadioEmeraldDim
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalLiveRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.PlaybackState
import com.example.ui.viewmodel.RoomMode
import com.example.ui.viewmodel.TransmissionState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChannelRoomScreen(
    channel: ChannelEntity,
    roomMode: RoomMode,
    messages: List<MessageEntity>,
    members: List<ChannelMemberEntity>,
    savedContacts: List<ContactEntity>,
    messageCount: Int,
    profile: UserProfile,
    transmissionState: TransmissionState,
    playbackState: PlaybackState,
    hasMicPermission: Boolean,
    onBack: () -> Unit,
    onToggleRoomMode: () -> Unit,
    onOpenChannelSettings: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenAttach: () -> Unit,
    onAddPersonClick: () -> Unit,
    onDirectMessageMember: (ChannelMemberEntity) -> Unit,
    onSaveDirectContact: (name: String, alias: String) -> Unit,
    onSendText: (String) -> Unit,
    onEditMessage: (MessageEntity, String) -> Unit,
    onDeleteMessage: (MessageEntity) -> Unit,
    onNotify: (String) -> Unit,
    onStartTransmission: () -> Unit,
    onStopTransmission: () -> Unit,
    onCancelTransmission: () -> Unit,
    onPlayVoice: (MessageEntity) -> Unit,
    onImageClick: (String) -> Unit,
    onOpenFile: (MessageEntity) -> Unit,
    onSendToque: () -> Unit,
    onDialPhone: (String) -> Unit,
    pendingEvents: List<PendingEvent> = emptyList(),
    onOpenPendingEvent: (PendingEvent) -> Unit = {},
    onClearPendingEvents: () -> Unit = {},
    customStickers: List<CustomStickerRecord> = emptyList(),
    stickerPacks: List<RemoteStickerPack> = emptyList(),
    installedStickerPackIds: Set<String> = emptySet(),
    onSendSticker: (stickerCode: String, localPhotoPath: String?) -> Unit = { _, _ -> },
    onCreateCustomStickerFromPhoto: () -> Unit = {},
    onDeleteCustomSticker: (CustomStickerRecord) -> Unit = {},
    onDownloadStickerPack: (RemoteStickerPack) -> Unit = {},
    onRemoveStickerPack: (RemoteStickerPack) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val clipboard = LocalClipboardManager.current
    val density = LocalDensity.current
    val isKeyboardOpen = WindowInsets.ime.getBottom(density) > 0
    val isPrivate = channel.isPrivate
    val isDirect = channel.isDirectChat
    val accentColor = if (isPrivate) PrivateCyan else RadioEmerald
    val accentDim = if (isPrivate) PrivateCyanDim else RadioEmeraldDim
    val saveEnabled = channel.saveAudioEnabled

    val sortedMembers = remember(members, profile.displayName, profile.phoneNumber) {
        if (members.isEmpty()) {
            listOf(
                ChannelMemberEntity(
                    id = -1L,
                    channelId = channel.id,
                    displayName = profile.displayName,
                    phoneNumber = profile.phoneNumber,
                    normalizedPhone = profile.phoneNumber,
                    isAdmin = channel.ownerIsAdmin,
                    isSelf = true
                )
            )
        } else {
            members.sortedWith(
                compareByDescending<ChannelMemberEntity> { it.isSelf }
                    .thenBy { it.displayName.lowercase() }
            )
        }
    }

    val savedDirectContact = remember(isDirect, channel.contactPhone, savedContacts) {
        if (!isDirect || channel.contactPhone.isNullOrBlank()) null
        else {
            val norm = RadioRepository.normalizePhone(channel.contactPhone)
            savedContacts.firstOrNull { it.normalizedPhone == norm }
        }
    }
    val isDirectSaved = savedDirectContact != null
    val directHeaderTitle = remember(isDirect, savedDirectContact, channel.contactPhone, channel.code) {
        when {
            !isDirect -> channel.name
            savedDirectContact != null -> if (savedDirectContact.alias.isNotBlank()) {
                "${savedDirectContact.displayName} (${savedDirectContact.alias})"
            } else {
                savedDirectContact.displayName
            }
            else -> channel.contactPhone ?: channel.code
        }
    }

    val playingMessage = remember(messages, playbackState.playingMessageId) {
        messages.firstOrNull { it.id == playbackState.playingMessageId }
    }
    val isSelfSpeakingDirect = transmissionState.isTransmitting || (playingMessage?.isOutgoing == true)
    val isOtherSpeakingDirect = playingMessage != null && !playingMessage.isOutgoing

    var draft by remember { mutableStateOf("") }
    var selectedMessageForActions by remember { mutableStateOf<MessageEntity?>(null) }
    var editingMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var selectedMemberForInfo by remember { mutableStateOf<ChannelMemberEntity?>(null) }
    var showSaveDirectContactDialog by remember { mutableStateOf(false) }
    var showEmojiStickerSheet by remember { mutableStateOf(false) }
    val chatListState = rememberLazyListState()

    LaunchedEffect(messages.size, roomMode) {
        if (roomMode == RoomMode.CHAT && messages.isNotEmpty()) {
            chatListState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .imePadding()
        ) {
            // Room Top Header: Settings gear icon (NO user avatar inside chats/channels!)
            Surface(
                color = AnodizedSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("room_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = TextPrimary
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(if (isDirect) CircleShape else RoundedCornerShape(12.dp))
                            .background(accentDim)
                            .border(
                                1.dp,
                                accentColor.copy(alpha = 0.45f),
                                if (isDirect) CircleShape else RoundedCornerShape(12.dp)
                            )
                    ) {
                        if (isDirect) {
                            if (isDirectSaved) {
                                Text(
                                    text = directHeaderTitle.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accentColor
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = channelIconFor(channel.channelIcon),
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = directHeaderTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isDirect && !isDirectSaved -> "No guardado"
                                isDirect -> channel.contactPhone ?: channel.code
                                else -> "${channel.code} • ${channel.frequencyMhz} MHz"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDirect && !isDirectSaved) SignalAmber else LcdAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isDirect) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onSendToque)
                                .testTag("room_toque_button")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SignalAmber.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = "Dar toque",
                                        tint = SignalAmber,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = "Toque",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SignalAmber
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    NotificationBellMenu(
                        events = pendingEvents,
                        onEventClick = onOpenPendingEvent,
                        onClearAll = onClearPendingEvents
                    )
                    IconButton(
                        onClick = onOpenChannelSettings,
                        modifier = Modifier.testTag("room_channel_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Configuración del canal",
                            tint = TextPrimary,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }

            // Inline microphone permission banner if needed
            AnimatedVisibility(visible = !hasMicPermission) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PanelElevated,
                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MicOff,
                            contentDescription = null,
                            tint = SignalAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.mic_permission_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.mic_permission_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRequestMicPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalAmber,
                                contentColor = ObsidianBg
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Activar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Direct 1-on-1 chat: both people side by side at the top with animated speaking wave rings
            if (isDirect) {
                val otherPhone = channel.contactPhone.orEmpty()
                DirectParticipantsStage(
                    selfName = profile.displayName.ifBlank { "Tú" },
                    selfAvatarIcon = avatarIconFor(profile.avatarOption),
                    otherLabel = if (isDirectSaved) directHeaderTitle else otherPhone.ifBlank { channel.code },
                    otherSubtitle = if (isDirectSaved) otherPhone else "",
                    otherAvatarIcon = if (isDirectSaved) null else Icons.Rounded.Person,
                    showSaveContactButton = !isDirectSaved && otherPhone.isNotBlank(),
                    isSelfSpeaking = isSelfSpeakingDirect,
                    isOtherSpeaking = isOtherSpeakingDirect,
                    isTransmitting = transmissionState.isTransmitting,
                    isSavingAudio = saveEnabled,
                    elapsedMs = transmissionState.elapsedMs,
                    onSaveContactClick = { showSaveDirectContactDialog = true },
                    onCancelTransmission = onCancelTransmission
                )
            }

            // Compact live audio indicator for group channels (visible in BOTH Radio and Chat views!)
            val activePlaybackSpeakerName = remember(playingMessage, sortedMembers, profile.displayName) {
                if (playingMessage == null) null
                else if (playingMessage.isOutgoing) "${profile.displayName.ifBlank { "Tú" }} (Tú)"
                else playingMessage.senderName.ifBlank { playingMessage.senderPhone }
            }
            val showGroupAudioStrip = !isDirect && (transmissionState.isTransmitting || (roomMode == RoomMode.CHAT && activePlaybackSpeakerName != null))
            AnimatedVisibility(visible = showGroupAudioStrip) {
                val isTx = transmissionState.isTransmitting
                val stripColor = when {
                    isTx && saveEnabled -> SignalAmber
                    isTx -> SignalLiveRed
                    playingMessage?.isOutgoing == true -> RadioEmerald
                    else -> PrivateCyan
                }
                val speakerLabel = when {
                    isTx -> "${profile.displayName.ifBlank { "Tú" }} (Tú)"
                    else -> activePlaybackSpeakerName.orEmpty()
                }
                val statusLabel = when {
                    isTx && saveEnabled -> "Grabando • ${RadioRepository.formatDurationSeconds(transmissionState.elapsedMs / 1000L)}"
                    isTx -> "Hablando • ${RadioRepository.formatDurationSeconds(transmissionState.elapsedMs / 1000L)}"
                    else -> "Reproduciendo audio en el canal"
                }
                Surface(
                    color = stripColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, stripColor.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            SpeakingAvatarBubble(
                                name = speakerLabel,
                                accentColor = stripColor,
                                isSpeaking = true,
                                innerSize = 26.dp,
                                stageSize = 40.dp,
                                icon = if (isTx || playingMessage?.isOutgoing == true) avatarIconFor(profile.avatarOption) else null,
                                monogram = speakerLabel.take(1).uppercase(),
                                showStatusDot = false
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = speakerLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = stripColor,
                                    maxLines = 1
                                )
                            }
                        }
                        if (isTx) {
                            IconButton(
                                onClick = onCancelTransmission,
                                modifier = Modifier.testTag("cancel_tx_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancelar", tint = TextPrimary)
                            }
                        }
                    }
                }
            }

            // Main content: Clean People Roster (for group channels) OR Chat timeline
            AnimatedContent(
                targetState = roomMode,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                label = "room_mode_content",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { mode ->
                if (mode == RoomMode.RADIO && !isDirect) {
                    // GROUP CHANNEL: Clean tight roster (self first, then alphabetical) with glowing speaking ball
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = 12.dp,
                            bottom = 148.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (channel.description.isNotBlank()) {
                            item {
                                Text(
                                    text = channel.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Personas en canal (${sortedMembers.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                if (channel.ownerIsAdmin) {
                                    OutlinedButton(
                                        onClick = onAddPersonClick,
                                        border = BorderStroke(1.dp, PrivateCyan.copy(alpha = 0.5f)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("channel_add_person_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonAdd,
                                            contentDescription = null,
                                            tint = PrivateCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Añadir", color = PrivateCyan, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Mantén presionado a un usuario para ver su perfil o escribirle directo.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = AnodizedSurface,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    sortedMembers.forEachIndexed { index, member ->
                                        if (index > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(1.dp)
                                                    .background(HairlineBorder.copy(alpha = 0.55f))
                                            )
                                        }
                                        val isSpeakingNow = when {
                                            member.isSelf -> transmissionState.isTransmitting || (playingMessage?.isOutgoing == true)
                                            playingMessage != null && !playingMessage.isOutgoing -> {
                                                val playNorm = RadioRepository.normalizePhone(playingMessage.senderPhone)
                                                playNorm == member.normalizedPhone || playingMessage.senderName == member.displayName
                                            }
                                            else -> false
                                        }
                                        ChannelWaveMemberRow(
                                            name = if (member.isSelf) "${member.displayName} (Tú)" else member.displayName,
                                            phone = member.phoneNumber,
                                            isAdmin = member.isAdmin,
                                            isSpeaking = isSpeakingNow,
                                            isSavingAudio = saveEnabled && member.isSelf && transmissionState.isTransmitting,
                                            isOnline = member.isSelf,
                                            avatarIcon = if (member.isSelf) avatarIconFor(profile.avatarOption) else null,
                                            accent = if (member.isSelf) accentColor else PrivateCyan,
                                            onLongPress = { selectedMemberForInfo = member },
                                            onDial = if (!member.isSelf && member.phoneNumber.isNotBlank()) {
                                                { onDialPhone(member.phoneNumber) }
                                            } else null,
                                            testTag = "channel_member_row_${member.id}"
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // CHAT VIEW (and default view inside direct 1-on-1 chats)
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = chatListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (messages.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isDirect) {
                                                "Escribe un mensaje, adjunta un archivo o usa el micrófono."
                                            } else {
                                                "Escribe un mensaje, adjunta un archivo o habla con el botón central."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            } else {
                                item {
                                    Text(
                                        text = "Mantén presionado un mensaje para editarlo o borrarlo (máx. 3 min).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextTertiary,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                                items(messages, key = { it.id }) { msg ->
                                    MessageBubble(
                                        message = msg,
                                        isPlaying = playbackState.playingMessageId == msg.id,
                                        playProgress = if (playbackState.playingMessageId == msg.id) playbackState.progress else 0f,
                                        isPrivateChannel = isPrivate,
                                        onPlayVoiceClick = onPlayVoice,
                                        onImageClick = onImageClick,
                                        onOpenFileClick = onOpenFile,
                                        onLongPress = { selectedMessageForActions = it },
                                        availableStickerPacks = stickerPacks
                                    )
                                }
                            }
                        }

                        if (isDirect || isKeyboardOpen) {
                            DirectChatComposer(
                                value = draft,
                                placeholderText = if (isDirect) "Mensaje a $directHeaderTitle…" else "Mensaje en ${channel.code}…",
                                accentColor = accentColor,
                                isTransmitting = transmissionState.isTransmitting,
                                isSavingAudio = saveEnabled,
                                holdToTalkMode = profile.holdToTalk,
                                onValueChange = { draft = it },
                                onAttachClick = onOpenAttach,
                                onEmojiClick = { showEmojiStickerSheet = true },
                                onSendClick = {
                                    if (draft.isNotBlank()) {
                                        onSendText(draft)
                                        draft = ""
                                    }
                                },
                                onStartTransmission = onStartTransmission,
                                onStopTransmission = onStopTransmission,
                                applyNavigationBarInsets = !isKeyboardOpen
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 104.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = draft,
                                    onValueChange = { draft = it },
                                    placeholder = {
                                        Text(
                                            text = "Mensaje en ${channel.code}…",
                                            color = TextTertiary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showEmojiStickerSheet = true },
                                            modifier = Modifier.testTag("group_emoji_sticker_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EmojiEmotions,
                                                contentDescription = "Emojis y stickers",
                                                tint = SignalAmber,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    },
                                    maxLines = 3,
                                    shape = RoundedCornerShape(22.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = accentColor,
                                        unfocusedBorderColor = HairlineBorder,
                                        focusedContainerColor = AnodizedSurface,
                                        unfocusedContainerColor = AnodizedSurface,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        cursorColor = SignalAmber
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("room_chat_input")
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = {
                                        if (draft.isNotBlank()) {
                                            onSendText(draft)
                                            draft = ""
                                        }
                                    },
                                    enabled = draft.isNotBlank(),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (draft.isNotBlank()) RadioEmerald else PanelElevated)
                                        .testTag("room_chat_send")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Enviar mensaje",
                                        tint = if (draft.isNotBlank()) ObsidianBg else TextTertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!isDirect && !isKeyboardOpen) {
            BottomPttDock(
                isTransmitting = transmissionState.isTransmitting,
                isSavingAudio = saveEnabled,
                isChatModeActive = roomMode == RoomMode.CHAT,
                holdToTalkMode = profile.holdToTalk,
                messageCount = messageCount,
                onChatClick = onToggleRoomMode,
                onAttachClick = onOpenAttach,
                onStartTransmission = onStartTransmission,
                onStopTransmission = onStopTransmission,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    selectedMessageForActions?.let { targetMessage ->
        MessageActionsSheet(
            message = targetMessage,
            onDismiss = { selectedMessageForActions = null },
            onEditClick = { editingMessage = it },
            onDeleteClick = onDeleteMessage,
            onCopyTextClick = { text ->
                clipboard.setText(AnnotatedString(text))
                onNotify("Texto copiado")
            }
        )
    }

    editingMessage?.let { targetMessage ->
        EditMessageDialog(
            message = targetMessage,
            onDismiss = { editingMessage = null },
            onConfirm = { newText ->
                onEditMessage(targetMessage, newText)
            }
        )
    }

    selectedMemberForInfo?.let { targetMember ->
        val isMemberSaved = remember(targetMember, savedContacts) {
            savedContacts.any { it.normalizedPhone == targetMember.normalizedPhone }
        }
        MemberInfoSheet(
            member = targetMember,
            avatarIcon = if (targetMember.isSelf) avatarIconFor(profile.avatarOption) else null,
            selfDescriptionFallback = profile.description,
            isSavedContact = isMemberSaved,
            onDismiss = { selectedMemberForInfo = null },
            onDirectMessage = onDirectMessageMember,
            onDialPhone = onDialPhone
        )
    }

    if (showSaveDirectContactDialog && !channel.contactPhone.isNullOrBlank()) {
        SaveDirectContactDialog(
            phoneNumber = channel.contactPhone,
            onDismiss = { showSaveDirectContactDialog = false },
            onSave = onSaveDirectContact
        )
    }

    if (showEmojiStickerSheet) {
        EmojiStickerSheet(
            customStickers = customStickers,
            stickerPacks = stickerPacks,
            installedPackIds = installedStickerPackIds,
            onDismiss = { showEmojiStickerSheet = false },
            onSelectEmoji = { emoji -> draft += emoji },
            onSendAnimatedSticker = { stickerId ->
                onSendSticker("anim:$stickerId", null)
            },
            onSendPackSticker = { packId, itemId, emoji, label ->
                onSendSticker("pack:$packId:$itemId:$emoji:$label", null)
            },
            onSendCustomSticker = { record ->
                onSendSticker("photo:${record.id}", record.filePath)
            },
            onCreateCustomStickerFromPhoto = onCreateCustomStickerFromPhoto,
            onDeleteCustomSticker = onDeleteCustomSticker,
            onDownloadPack = onDownloadStickerPack,
            onRemovePack = onRemoveStickerPack
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChannelWaveMemberRow(
    name: String,
    phone: String,
    isAdmin: Boolean,
    isSpeaking: Boolean,
    isSavingAudio: Boolean,
    isOnline: Boolean,
    avatarIcon: ImageVector?,
    accent: Color,
    onLongPress: () -> Unit,
    onDial: (() -> Unit)?,
    testTag: String
) {
    val activeAccent = if (isSavingAudio) SignalAmber else accent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSpeaking) activeAccent.copy(alpha = 0.08f) else Color.Transparent)
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPress
            )
            .testTag(testTag)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Prominent wave-ring animation directly around the user's circular icon
        SpeakingAvatarBubble(
            name = name,
            accentColor = activeAccent,
            isSpeaking = isSpeaking,
            innerSize = 42.dp,
            stageSize = 62.dp,
            icon = avatarIcon,
            monogram = name.take(1).uppercase(),
            showStatusDot = true,
            isOnline = isOnline
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isSpeaking || isOnline) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isSpeaking) activeAccent else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isAdmin) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = SignalAmber.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "ADMIN",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SignalAmber,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = when {
                    isSavingAudio -> "Grabando en dispositivo…"
                    isSpeaking -> "Hablando…"
                    phone.isNotBlank() -> phone
                    else -> "En canal"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isSpeaking) activeAccent else TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onDial != null) {
            IconButton(onClick = onDial) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = "Llamar",
                    tint = RadioEmerald,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
