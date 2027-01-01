package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MessageType {
    TEXT,
    VOICE,
    IMAGE,
    FILE,
    SYSTEM,
    TOQUE,
    STICKER
}

enum class ChannelIconOption(val key: String, val label: String) {
    PUBLIC("public", "Público"),
    LOCK("lock", "Privado"),
    RADIO("radio", "Radio"),
    GROUPS("groups", "Grupo"),
    SHIELD("shield", "Seguridad"),
    TRUCK("truck", "Ruta"),
    CAMPAIGN("campaign", "Alerta"),
    BUILD("build", "Trabajo"),
    HEADSET("headset", "Equipo"),
    STAR("star", "Favorito");

    companion object {
        fun fromKey(key: String?, fallbackPrivate: Boolean = false): ChannelIconOption =
            entries.firstOrNull { it.key == key } ?: if (fallbackPrivate) LOCK else PUBLIC
    }
}

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String,
    val frequencyMhz: String,
    val description: String = "",
    val isPrivate: Boolean = false,
    val pinCode: String? = null,
    val contactPhone: String? = null,
    val contactName: String? = null,
    val lastActivityAt: Long = System.currentTimeMillis(),
    val lastPreview: String = "",
    val saveAudioEnabled: Boolean = false,
    val iconKey: String = "public",
    val ownerIsAdmin: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isDirectChat: Boolean
        get() = !contactPhone.isNullOrBlank()

    val channelIcon: ChannelIconOption
        get() = ChannelIconOption.fromKey(iconKey, isPrivate)
}

@Entity(
    tableName = "channel_members",
    foreignKeys = [
        ForeignKey(
            entity = ChannelEntity::class,
            parentColumns = ["id"],
            childColumns = ["channelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["channelId"]),
        Index(value = ["channelId", "normalizedPhone"], unique = true)
    ]
)
data class ChannelMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long,
    val displayName: String,
    val phoneNumber: String,
    val normalizedPhone: String,
    val isAdmin: Boolean = false,
    val isSelf: Boolean = false,
    val description: String = "",
    val joinedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "contacts",
    indices = [Index(value = ["normalizedPhone"], unique = true)]
)
data class ContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val phoneNumber: String,
    val normalizedPhone: String,
    val alias: String = "",
    val linkedChannelId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ChannelEntity::class,
            parentColumns = ["id"],
            childColumns = ["channelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["channelId"])]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long,
    val senderName: String,
    val senderPhone: String,
    val isOutgoing: Boolean = true,
    val type: String = MessageType.TEXT.name,
    val textContent: String = "",
    val attachmentPath: String? = null,
    val attachmentName: String? = null,
    val attachmentMimeType: String? = null,
    val attachmentSizeBytes: Long = 0L,
    val audioDurationMs: Long = 0L,
    val isEdited: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val messageType: MessageType
        get() = MessageType.entries.firstOrNull { it.name == type } ?: MessageType.TEXT
}
