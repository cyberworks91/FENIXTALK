package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.CustomStickerRecord
import com.example.data.remote.RemoteStickerPack
import com.example.ui.theme.AnodizedSurface
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.io.File

private enum class PickerTab(val label: String) {
    EMOJIS("Emojis"),
    ANIMATED("Animados"),
    MINE("Mis stickers"),
    PACKS("Paquetes")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmojiStickerSheet(
    customStickers: List<CustomStickerRecord>,
    stickerPacks: List<RemoteStickerPack>,
    installedPackIds: Set<String>,
    onDismiss: () -> Unit,
    onSelectEmoji: (String) -> Unit,
    onSendAnimatedSticker: (stickerId: String) -> Unit,
    onSendPackSticker: (packId: String, itemId: String, emoji: String, label: String) -> Unit,
    onSendCustomSticker: (CustomStickerRecord) -> Unit,
    onCreateCustomStickerFromPhoto: () -> Unit,
    onDeleteCustomSticker: (CustomStickerRecord) -> Unit,
    onDownloadPack: (RemoteStickerPack) -> Unit,
    onRemovePack: (RemoteStickerPack) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableStateOf(PickerTab.EMOJIS) }
    val allPacks = remember(stickerPacks) {
        if (stickerPacks.isNotEmpty()) stickerPacks else StickerCatalog.fallbackPacks
    }
    val installedPacks = remember(allPacks, installedPackIds) {
        allPacks.filter { installedPackIds.contains(it.id) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AnodizedSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 340.dp, max = 500.dp)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Emojis y Stickers",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("sticker_sheet_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = TextSecondary)
                }
            }

            // Tabs
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PanelElevated,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PickerTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val icon = when (tab) {
                            PickerTab.EMOJIS -> Icons.Rounded.EmojiEmotions
                            PickerTab.ANIMATED -> Icons.Rounded.AutoAwesome
                            PickerTab.MINE -> Icons.Rounded.PhotoLibrary
                            PickerTab.PACKS -> Icons.Rounded.Inventory2
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) SignalAmber else ObsidianBg.copy(alpha = 0f),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { activeTab = tab }
                                .testTag("sticker_tab_${tab.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) ObsidianBg else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) ObsidianBg else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (activeTab) {
                PickerTab.EMOJIS -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        StickerCatalog.emojiCategories.forEach { (title, emojis) ->
                            item {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                            item {
                                emojis.chunked(6).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        rowItems.forEach { emoji ->
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { onSelectEmoji(emoji) }
                                            ) {
                                                Text(text = emoji, fontSize = 26.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                PickerTab.ANIMATED -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(StickerCatalog.animatedStickers, key = { it.id }) { def ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable {
                                        onSendAnimatedSticker(def.id)
                                        onDismiss()
                                    }
                                    .testTag("send_anim_${def.id}")
                            ) {
                                AnimatedStickerBadge(def = def, size = 94.dp)
                            }
                        }
                    }
                }

                PickerTab.MINE -> {
                    Column(modifier = Modifier.weight(1f)) {
                        Button(
                            onClick = onCreateCustomStickerFromPhoto,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalAmber,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("create_sticker_from_photo_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Crear sticker desde una foto", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (customStickers.isEmpty()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = PanelElevated,
                                        border = BorderStroke(1.dp, HairlineBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Aún no tienes stickers propios. Elige una foto para crear el primero y enviarlo en cualquier chat.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            } else {
                                item {
                                    customStickers.chunked(3).forEach { row ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            row.forEach { st ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(108.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(PanelElevated)
                                                        .clickable {
                                                            onSendCustomSticker(st)
                                                            onDismiss()
                                                        }
                                                ) {
                                                    AsyncImage(
                                                        model = File(st.filePath),
                                                        contentDescription = "Sticker propio",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.matchParentSize()
                                                    )
                                                    IconButton(
                                                        onClick = { onDeleteCustomSticker(st) },
                                                        modifier = Modifier.align(Alignment.TopEnd)
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = ObsidianBg.copy(alpha = 0.72f)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.DeleteOutline,
                                                                contentDescription = "Eliminar sticker",
                                                                tint = DangerCoral,
                                                                modifier = Modifier
                                                                    .padding(4.dp)
                                                                    .size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            repeat(3 - row.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            if (installedPacks.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Paquetes descargados",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = RadioEmerald
                                    )
                                }
                                installedPacks.forEach { pack ->
                                    item(key = "installed_${pack.id}") {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = PanelElevated,
                                            border = BorderStroke(1.dp, HairlineBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = "${pack.previewEmoji} ${pack.name}",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = TextPrimary
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                pack.items.chunked(4).forEach { row ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        row.forEach { item ->
                                                            Surface(
                                                                shape = RoundedCornerShape(12.dp),
                                                                color = AnodizedSurface,
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .height(62.dp)
                                                                    .clickable {
                                                                        onSendPackSticker(pack.id, item.id, item.emoji, item.label)
                                                                        onDismiss()
                                                                    }
                                                            ) {
                                                                Column(
                                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                                    verticalArrangement = Arrangement.Center
                                                                ) {
                                                                    Text(text = item.emoji, fontSize = 24.sp)
                                                                    Text(
                                                                        text = item.label,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = TextSecondary,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        repeat(4 - row.size) {
                                                            Spacer(modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                PickerTab.PACKS -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(allPacks, key = { it.id }) { pack ->
                            val isInstalled = installedPackIds.contains(pack.id)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = PanelElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (isInstalled) RadioEmerald.copy(alpha = 0.5f) else HairlineBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = pack.previewEmoji, fontSize = 32.sp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pack.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "${pack.category} • ${pack.items.size} stickers",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SignalAmber
                                            )
                                            Text(
                                                text = pack.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        pack.items.take(6).forEach { it ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = AnodizedSurface
                                            ) {
                                                Text(
                                                    text = it.emoji,
                                                    fontSize = 20.sp,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (isInstalled) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = RadioEmerald,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Descargado en Mis stickers",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = RadioEmerald
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { onRemovePack(pack) },
                                                border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.5f)),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Text("Quitar", color = DangerCoral)
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = { onDownloadPack(pack) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SignalAmber,
                                                contentColor = ObsidianBg
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("download_pack_${pack.id}")
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Descargar paquete", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
