package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.RemoteStickerItem
import com.example.data.remote.RemoteStickerPack
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PrivateCyan
import com.example.ui.theme.RadioEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalLiveRed
import com.example.ui.theme.TextPrimary
import java.io.File

enum class StickerMotion {
    PULSE,
    BOUNCE,
    WOBBLE,
    FLOAT
}

enum class StickerAccent {
    AMBER,
    EMERALD,
    CYAN,
    RED
}

data class AnimatedStickerDef(
    val id: String,
    val emoji: String,
    val label: String,
    val accent: StickerAccent,
    val motion: StickerMotion
)

object StickerCatalog {
    val emojiCategories: List<Pair<String, List<String>>> = listOf(
        "Frecuentes" to listOf(
            "😀", "😂", "🤣", "😊", "😍", "😎", "🤩", "🙏",
            "👍", "👏", "🔥", "❤️", "🎉", "🫡", "👌", "🤝",
            "🎙️", "📻", "📡", "🚨", "⚡", "✅", "❌", "⏳"
        ),
        "Reacciones" to listOf(
            "😮", "😢", "😡", "🤔", "🥳", "😴", "🤯", "😇",
            "💪", "👀", "💯", "✨", "🌟", "💥", "🎯", "🛡️",
            "☕", "🍕", "🚗", "🚚", "🏠", "📍", "🔋", "🌧️"
        )
    )

    val animatedStickers: List<AnimatedStickerDef> = listOf(
        AnimatedStickerDef("anim_onair", "🎙️", "Al aire", StickerAccent.RED, StickerMotion.PULSE),
        AnimatedStickerDef("anim_roger", "🫡", "Roger!", StickerAccent.EMERALD, StickerMotion.BOUNCE),
        AnimatedStickerDef("anim_fire", "🔥", "Fuego", StickerAccent.AMBER, StickerMotion.WOBBLE),
        AnimatedStickerDef("anim_toque", "🔔", "¡Toque!", StickerAccent.AMBER, StickerMotion.WOBBLE),
        AnimatedStickerDef("anim_radio", "📻", "Copiado", StickerAccent.CYAN, StickerMotion.PULSE),
        AnimatedStickerDef("anim_party", "🎉", "¡Genial!", StickerAccent.AMBER, StickerMotion.BOUNCE),
        AnimatedStickerDef("anim_coffee", "☕", "Café", StickerAccent.EMERALD, StickerMotion.FLOAT),
        AnimatedStickerDef("anim_rocket", "🚀", "En ruta", StickerAccent.CYAN, StickerMotion.FLOAT),
        AnimatedStickerDef("anim_ok", "✅", "Listo", StickerAccent.EMERALD, StickerMotion.PULSE),
        AnimatedStickerDef("anim_alert", "🚨", "Alerta", StickerAccent.RED, StickerMotion.WOBBLE),
        AnimatedStickerDef("anim_love", "❤️", "Gracias", StickerAccent.RED, StickerMotion.PULSE),
        AnimatedStickerDef("anim_cool", "😎", "10-4!", StickerAccent.CYAN, StickerMotion.BOUNCE)
    )

    val fallbackPacks: List<RemoteStickerPack> = listOf(
        RemoteStickerPack(
            id = "pack-radio-tactico",
            name = "Radio Táctica",
            description = "Expresiones rápidas para canales y operativos de voz.",
            category = "Radio",
            previewEmoji = "📻",
            items = listOf(
                RemoteStickerItem("rt-roger", "🫡", "Roger!"),
                RemoteStickerItem("rt-copy", "📡", "Copiado"),
                RemoteStickerItem("rt-over", "🎙️", "Cambio"),
                RemoteStickerItem("rt-alert", "🚨", "Alerta"),
                RemoteStickerItem("rt-route", "🛣️", "En ruta"),
                RemoteStickerItem("rt-base", "🏠", "En base"),
                RemoteStickerItem("rt-standby", "⏳", "Espera"),
                RemoteStickerItem("rt-ok", "✅", "Confirmado")
            )
        ),
        RemoteStickerPack(
            id = "pack-fenix-animo",
            name = "Fenix Ánimo",
            description = "Reacciones con energía para tus chats diarios.",
            category = "Reacciones",
            previewEmoji = "🔥",
            items = listOf(
                RemoteStickerItem("fa-fire", "🔥", "Fuego"),
                RemoteStickerItem("fa-coffee", "☕", "Café"),
                RemoteStickerItem("fa-party", "🎉", "Genial"),
                RemoteStickerItem("fa-laugh", "😂", "Jajaja"),
                RemoteStickerItem("fa-heart", "❤️", "Gracias"),
                RemoteStickerItem("fa-clap", "👏", "Bravo"),
                RemoteStickerItem("fa-cool", "😎", "Listo"),
                RemoteStickerItem("fa-rocket", "🚀", "Vamos")
            )
        ),
        RemoteStickerPack(
            id = "pack-equipo-campo",
            name = "Equipo en Campo",
            description = "Íconos útiles para trabajo, clima y transporte.",
            category = "Trabajo",
            previewEmoji = "🚚",
            items = listOf(
                RemoteStickerItem("ec-truck", "🚚", "Unidad"),
                RemoteStickerItem("ec-rain", "🌧️", "Lluvia"),
                RemoteStickerItem("ec-wrench", "🔧", "Soporte"),
                RemoteStickerItem("ec-pin", "📍", "Ubicación"),
                RemoteStickerItem("ec-battery", "🔋", "Batería"),
                RemoteStickerItem("ec-shield", "🛡️", "Seguro"),
                RemoteStickerItem("ec-clock", "⏰", "Puntual"),
                RemoteStickerItem("ec-night", "🌙", "Turno noche")
            )
        )
    )

    fun findAnimated(id: String): AnimatedStickerDef? =
        animatedStickers.firstOrNull { it.id == id }

    fun findPackItem(
        packId: String,
        itemId: String,
        remotePacks: List<RemoteStickerPack>
    ): RemoteStickerItem? {
        val all = if (remotePacks.isNotEmpty()) remotePacks else fallbackPacks
        return all.firstOrNull { it.id == packId }?.items?.firstOrNull { it.id == itemId }
    }
}

@Composable
fun AnimatedStickerBadge(
    def: AnimatedStickerDef,
    size: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "sticker_${def.id}")
    val scale by transition.animateFloat(
        initialValue = if (def.motion == StickerMotion.PULSE) 0.92f else 1f,
        targetValue = if (def.motion == StickerMotion.PULSE) 1.09f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val offsetY by transition.animateFloat(
        initialValue = if (def.motion == StickerMotion.BOUNCE || def.motion == StickerMotion.FLOAT) -5f else 0f,
        targetValue = if (def.motion == StickerMotion.BOUNCE || def.motion == StickerMotion.FLOAT) 5f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (def.motion == StickerMotion.BOUNCE) 460 else 1100,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "offsetY"
    )
    val rotation by transition.animateFloat(
        initialValue = if (def.motion == StickerMotion.WOBBLE) -10f else 0f,
        targetValue = if (def.motion == StickerMotion.WOBBLE) 10f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rotation"
    )

    val accentColor = when (def.accent) {
        StickerAccent.AMBER -> SignalAmber
        StickerAccent.EMERALD -> RadioEmerald
        StickerAccent.CYAN -> PrivateCyan
        StickerAccent.RED -> SignalLiveRed
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = accentColor.copy(alpha = 0.16f),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f)),
        modifier = modifier.size(size)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        ) {
            Text(
                text = def.emoji,
                fontSize = (size.value * 0.42f).sp,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationY = offsetY
                    rotationZ = rotation
                }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = def.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun StickerBubbleContent(
    stickerCode: String,
    attachmentPath: String?,
    availablePacks: List<RemoteStickerPack>,
    modifier: Modifier = Modifier
) {
    when {
        stickerCode.startsWith("anim:") -> {
            val animId = stickerCode.removePrefix("anim:")
            val def = StickerCatalog.findAnimated(animId) ?: StickerCatalog.animatedStickers.first()
            AnimatedStickerBadge(def = def, size = 120.dp, modifier = modifier)
        }

        stickerCode.startsWith("pack:") -> {
            val parts = stickerCode.split(":")
            val packId = parts.getOrNull(1).orEmpty()
            val itemId = parts.getOrNull(2).orEmpty()
            val item = StickerCatalog.findPackItem(packId, itemId, availablePacks)
            val emoji = item?.emoji ?: parts.getOrNull(3)?.ifBlank { "✨" } ?: "✨"
            val label = item?.label ?: parts.getOrNull(4).orEmpty()
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PanelElevated,
                border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.4f)),
                modifier = modifier.size(120.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    Text(text = emoji, fontSize = 52.sp)
                    if (label.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        !attachmentPath.isNullOrBlank() && File(attachmentPath).exists() -> {
            Box(
                modifier = modifier
                    .size(144.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Transparent)
            ) {
                AsyncImage(
                    model = File(attachmentPath),
                    contentDescription = "Sticker personalizado",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        else -> {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PanelElevated,
                modifier = modifier.size(110.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stickerCode.ifBlank { "✨" },
                        fontSize = 44.sp
                    )
                }
            }
        }
    }
}
