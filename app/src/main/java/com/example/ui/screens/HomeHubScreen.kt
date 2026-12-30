package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.ContactEntity
import com.example.data.local.PendingEvent
import com.example.data.local.UserProfile
import com.example.data.repository.RadioRepository
import com.example.ui.components.BottomHomeDock
import com.example.ui.components.NotificationBellMenu
import com.example.ui.components.UserAvatarImage
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LcdAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelHighest
import com.example.ui.theme.PrivateCyan
import com.example.ui.theme.PrivateCyanDim
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.RadioEmeraldDim
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.viewmodel.HomeTab

@Composable
fun HomeHubScreen(
    selectedTab: HomeTab,
    channels: List<ChannelEntity>,
    contacts: List<ContactEntity>,
    profile: UserProfile,
    onSelectTab: (HomeTab) -> Unit,
    onAddClick: () -> Unit,
    onOpenChannel: (ChannelEntity, Boolean) -> Unit,
    onDeleteChannel: (ChannelEntity) -> Unit,
    onOpenDirectContact: (ContactEntity) -> Unit,
    onDeleteContact: (ContactEntity) -> Unit,
    onAddPersonClick: () -> Unit,
    onPickFromAgenda: () -> Unit,
    onCreateChannelClick: (isPrivate: Boolean) -> Unit,
    onOpenProfile: () -> Unit,
    onSendToqueToChannel: (ChannelEntity) -> Unit,
    onSendToqueToContact: (ContactEntity) -> Unit,
    pendingEvents: List<PendingEvent> = emptyList(),
    onOpenPendingEvent: (PendingEvent) -> Unit = {},
    onClearPendingEvents: () -> Unit = {},
    isCloudConnected: Boolean = false,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var channelFilter by remember { mutableIntStateOf(0) } // 0 = Todos, 1 = Públicos, 2 = Privados

    val groupChannels = remember(channels, channelFilter, searchQuery) {
        channels.filter { !it.isDirectChat }
            .filter {
                when (channelFilter) {
                    1 -> !it.isPrivate
                    2 -> it.isPrivate
                    else -> true
                }
            }
            .filter {
                searchQuery.isBlank() ||
                    it.name.contains(searchQuery, ignoreCase = true) ||
                    it.code.contains(searchQuery, ignoreCase = true) ||
                    it.frequencyMhz.contains(searchQuery, ignoreCase = true)
            }
    }

    val directChats = remember(channels, contacts, searchQuery) {
        channels.filter { it.isDirectChat }
            .filter { chat ->
                if (searchQuery.isBlank()) return@filter true
                val norm = chat.contactPhone?.let(RadioRepository::normalizePhone)
                val saved = contacts.firstOrNull { it.normalizedPhone == norm }
                val phoneMatches = chat.contactPhone?.contains(searchQuery, ignoreCase = true) == true
                val savedNameMatches = saved != null && (
                    saved.displayName.contains(searchQuery, ignoreCase = true) ||
                        saved.alias.contains(searchQuery, ignoreCase = true)
                    )
                phoneMatches || savedNameMatches
            }
    }

    val contactsWithoutDirectChannel = remember(contacts, directChats, searchQuery) {
        val directPhones = directChats.mapNotNull { it.contactPhone }.toSet()
        contacts.filter { it.normalizedPhone !in directPhones }
            .filter {
                searchQuery.isBlank() ||
                    it.displayName.contains(searchQuery, ignoreCase = true) ||
                    it.phoneNumber.contains(searchQuery, ignoreCase = true) ||
                    it.alias.contains(searchQuery, ignoreCase = true)
            }
    }

    val totalGroupChannelsCount = remember(channels) { channels.count { !it.isDirectChat } }
    val totalChatsCount = remember(channels, contacts) {
        val directPhones = channels.filter { it.isDirectChat }.mapNotNull { it.contactPhone }.toSet()
        directPhones.size + contacts.count { it.normalizedPhone !in directPhones }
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
        ) {
            // Top App Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.fenixtalk_logo),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isCloudConnected) RadioEmeraldDim else PanelHighest,
                                border = BorderStroke(1.dp, if (isCloudConnected) RadioEmerald.copy(alpha = 0.6f) else HairlineBorder)
                            ) {
                                Text(
                                    text = if (isCloudConnected) "CLOUD" else stringResource(R.string.mode_local_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = if (isCloudConnected) RadioEmerald else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (selectedTab == HomeTab.CHATS) "Personas y números" else "Canales públicos y privados",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    NotificationBellMenu(
                        events = pendingEvents,
                        onEventClick = onOpenPendingEvent,
                        onClearAll = onClearPendingEvents
                    )
                    if (pendingEvents.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    UserAvatarImage(
                        profile = profile,
                        size = 48.dp,
                        borderWidth = 1.5.dp,
                        borderColor = SignalAmber.copy(alpha = 0.65f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("home_profile_button")
                    )
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = if (selectedTab == HomeTab.CHATS) "Buscar persona o número…" else "Buscar canal o frecuencia…",
                        color = TextTertiary
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary)
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SignalAmber,
                    unfocusedBorderColor = HairlineBorder,
                    focusedContainerColor = AnodizedSurface,
                    unfocusedContainerColor = AnodizedSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = SignalAmber
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Filter chips on Canales tab
            if (selectedTab == HomeTab.CANALES) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = channelFilter == 0,
                        onClick = { channelFilter = 0 },
                        label = { Text("Todos") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SignalAmber.copy(alpha = 0.2f),
                            selectedLabelColor = SignalAmber
                        ),
                        modifier = Modifier.testTag("filter_channels_all")
                    )
                    FilterChip(
                        selected = channelFilter == 1,
                        onClick = { channelFilter = 1 },
                        label = { Text("Públicos") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RadioEmeraldDim,
                            selectedLabelColor = RadioEmerald,
                            selectedLeadingIconColor = RadioEmerald
                        ),
                        modifier = Modifier.testTag("filter_channels_public")
                    )
                    FilterChip(
                        selected = channelFilter == 2,
                        onClick = { channelFilter = 2 },
                        label = { Text("Privados") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrivateCyanDim,
                            selectedLabelColor = PrivateCyan,
                            selectedLeadingIconColor = PrivateCyan
                        ),
                        modifier = Modifier.testTag("filter_channels_private")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Main content list
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 148.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == HomeTab.CANALES) {
                    if (groupChannels.isEmpty()) {
                        item {
                            HomeEmptyStateCard(
                                title = "No hay canales en esta vista",
                                subtitle = "Toca el botón central + para crear un canal público o privado.",
                                ctaLabel = "Crear canal",
                                onCtaClick = { onCreateChannelClick(channelFilter == 2) }
                            )
                        }
                    } else {
                        items(groupChannels, key = { it.id }) { channel ->
                            HomeChannelCard(
                                channel = channel,
                                savedContact = null,
                                canDelete = groupChannels.size > 1 || channels.size > 1,
                                onClick = { onOpenChannel(channel, false) },
                                onDelete = { onDeleteChannel(channel) },
                                onSendToque = null
                            )
                        }
                    }
                } else {
                    // Quick actions on Chats tab
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onAddPersonClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SignalAmber,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chats_add_by_phone")
                            ) {
                                Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Por número", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onPickFromAgenda,
                                border = BorderStroke(1.dp, PrivateCyan.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chats_pick_agenda")
                            ) {
                                Icon(
                                    Icons.Rounded.Contacts,
                                    contentDescription = null,
                                    tint = PrivateCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Agenda", color = PrivateCyan)
                            }
                        }
                    }

                    if (directChats.isEmpty() && contactsWithoutDirectChannel.isEmpty()) {
                        item {
                            HomeEmptyStateCard(
                                title = "Inicia un chat directo",
                                subtitle = "Toca + o usa \"Por número\" para añadir a una persona y entrar a su walkie-talkie privado.",
                                ctaLabel = "Añadir persona",
                                onCtaClick = onAddPersonClick
                            )
                        }
                    } else {
                        if (directChats.isNotEmpty()) {
                            items(directChats, key = { "direct_${it.id}" }) { chatChannel ->
                                val savedContact = remember(chatChannel.contactPhone, contacts) {
                                    val norm = chatChannel.contactPhone?.let(RadioRepository::normalizePhone)
                                    contacts.firstOrNull { it.normalizedPhone == norm }
                                }
                                HomeChannelCard(
                                    channel = chatChannel,
                                    savedContact = savedContact,
                                    canDelete = true,
                                    onClick = { onOpenChannel(chatChannel, true) },
                                    onDelete = { onDeleteChannel(chatChannel) },
                                    onSendToque = { onSendToqueToChannel(chatChannel) }
                                )
                            }
                        }
                        if (contactsWithoutDirectChannel.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Contactos guardados",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(contactsWithoutDirectChannel, key = { "contact_${it.id}" }) { contact ->
                                HomeContactCard(
                                    contact = contact,
                                    onOpenChat = { onOpenDirectContact(contact) },
                                    onSendToque = { onSendToqueToContact(contact) },
                                    onDelete = { onDeleteContact(contact) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Main screen bottom dock: Chats | + | Canales
        BottomHomeDock(
            selectedTab = selectedTab,
            chatsCount = totalChatsCount,
            channelsCount = totalGroupChannelsCount,
            onSelectChats = { onSelectTab(HomeTab.CHATS) },
            onSelectCanales = { onSelectTab(HomeTab.CANALES) },
            onAddClick = onAddClick,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun HomeChannelCard(
    channel: ChannelEntity,
    savedContact: ContactEntity?,
    canDelete: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onSendToque: (() -> Unit)?
) {
    val accent = if (channel.isPrivate) PrivateCyan else RadioEmerald
    val accentDim = if (channel.isPrivate) PrivateCyanDim else RadioEmeraldDim
    val isUnsavedDirect = channel.isDirectChat && savedContact == null
    val cardTitle = when {
        !channel.isDirectChat -> channel.name
        savedContact != null -> if (savedContact.alias.isNotBlank()) {
            "${savedContact.displayName} (${savedContact.alias})"
        } else {
            savedContact.displayName
        }
        else -> channel.contactPhone ?: channel.code
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AnodizedSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("home_channel_card_${channel.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(if (channel.isDirectChat) CircleShape else RoundedCornerShape(14.dp))
                    .background(accentDim)
                    .border(
                        1.dp,
                        accent.copy(alpha = 0.45f),
                        if (channel.isDirectChat) CircleShape else RoundedCornerShape(14.dp)
                    )
            ) {
                if (channel.isDirectChat) {
                    if (isUnsavedDirect) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = cardTitle.take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = accent
                        )
                    }
                } else {
                    Icon(
                        imageVector = channelIconFor(channel.channelIcon),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = cardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (channel.saveAudioEnabled) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = "Guardando audios",
                            tint = SignalAmber,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        isUnsavedDirect -> "No guardado"
                        channel.isDirectChat -> channel.contactPhone ?: channel.code
                        else -> "${channel.code} • ${channel.frequencyMhz} MHz • ${if (channel.isPrivate) "Privado" else "Público"}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUnsavedDirect) SignalAmber else LcdAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (channel.lastPreview.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = channel.lastPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onSendToque != null) {
                IconButton(
                    onClick = onSendToque,
                    modifier = Modifier.testTag("home_toque_button_${channel.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Dar toque",
                        tint = SignalAmber,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_home_channel_${channel.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar",
                        tint = TextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeContactCard(
    contact: ContactEntity,
    onOpenChat: () -> Unit,
    onSendToque: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AnodizedSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenChat)
            .testTag("home_contact_card_${contact.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(PrivateCyanDim)
                    .border(1.dp, PrivateCyan.copy(alpha = 0.45f), CircleShape)
            ) {
                Text(
                    text = contact.displayName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = PrivateCyan
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.labelMedium,
                    color = LcdAmber
                )
            }
            IconButton(
                onClick = onSendToque,
                modifier = Modifier.testTag("home_contact_toque_button_${contact.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = "Dar toque",
                    tint = SignalAmber,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar contacto",
                    tint = TextTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeEmptyStateCard(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AnodizedSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(20.dp)
        ) {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_channels_empty)
            } else {
                null
            }
            AsyncImage(
                model = R.drawable.img_channels_empty,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onCtaClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SignalAmber,
                    contentColor = ObsidianBg
                )
            ) {
                Text(ctaLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}
