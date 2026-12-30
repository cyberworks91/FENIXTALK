package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.AppDatabase
import com.example.data.local.ChannelDao
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelIconOption
import com.example.data.local.ChannelMemberDao
import com.example.data.local.ChannelMemberEntity
import com.example.data.local.ContactDao
import com.example.data.local.ContactEntity
import com.example.data.local.MessageDao
import com.example.data.local.MessageEntity
import com.example.data.local.MessageType
import com.example.data.remote.CloudflareConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class CopiedAttachment(
    val absolutePath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isImage: Boolean
)

class RadioRepository(
    private val context: Context,
    private val channelDao: ChannelDao,
    private val channelMemberDao: ChannelMemberDao,
    private val contactDao: ContactDao,
    private val messageDao: MessageDao
) {
    val channels: Flow<List<ChannelEntity>> = channelDao.observeAllChannels()
    val contacts: Flow<List<ContactEntity>> = contactDao.observeAllContacts()

    fun observeMessages(channelId: Long): Flow<List<MessageEntity>> =
        messageDao.observeMessagesForChannel(channelId)

    fun observeMembers(channelId: Long): Flow<List<ChannelMemberEntity>> =
        channelMemberDao.observeMembersForChannel(channelId)

    fun observeMessageCount(channelId: Long): Flow<Int> =
        messageDao.observeMessageCount(channelId)

    suspend fun ensureDefaultChannels(
        selfName: String = "Operador 01",
        selfPhone: String = "",
        selfDescription: String = ""
    ) = withContext(Dispatchers.IO) {
        if (channelDao.countChannels() > 0) return@withContext
        val now = System.currentTimeMillis()
        val ch1 = channelDao.insertChannel(
            ChannelEntity(
                name = "Canal General",
                code = "CH-01",
                frequencyMhz = "446.006",
                description = "Frecuencia abierta para conversación diaria y pruebas de audio.",
                isPrivate = false,
                iconKey = ChannelIconOption.PUBLIC.key,
                ownerIsAdmin = true,
                lastActivityAt = now,
                lastPreview = "Canal listo para conversar"
            )
        )
        ensureSelfMember(ch1, selfName, selfPhone, selfDescription, isAdmin = true)

        val ch2 = channelDao.insertChannel(
            ChannelEntity(
                name = "Tráfico y Ruta",
                code = "CH-02",
                frequencyMhz = "446.018",
                description = "Canal público para reportes de camino y ubicación por voz.",
                isPrivate = false,
                iconKey = ChannelIconOption.TRUCK.key,
                ownerIsAdmin = true,
                lastActivityAt = now - 60_000L,
                lastPreview = "Frecuencia pública disponible"
            )
        )
        ensureSelfMember(ch2, selfName, selfPhone, selfDescription, isAdmin = true)

        val ch3 = channelDao.insertChannel(
            ChannelEntity(
                name = "Equipo Privado",
                code = "PV-01",
                frequencyMhz = "446.093",
                description = "Canal privado protegido con PIN para grupo cerrado.",
                isPrivate = true,
                pinCode = "1234",
                iconKey = ChannelIconOption.LOCK.key,
                ownerIsAdmin = true,
                lastActivityAt = now - 120_000L,
                lastPreview = "Protegido con PIN (predeterminado: 1234)"
            )
        )
        ensureSelfMember(ch3, selfName, selfPhone, selfDescription, isAdmin = true)

        messageDao.insertMessage(
            MessageEntity(
                channelId = ch1,
                senderName = "Sistema FenixTalk",
                senderPhone = "LOCAL",
                isOutgoing = false,
                type = MessageType.SYSTEM.name,
                textContent = "Bienvenido a FenixTalk. Toca el botón central para hablar, Chat para escribir o Adjuntar para enviar fotos y documentos.",
                createdAt = now
            )
        )
    }

    suspend fun ensureSelfMember(
        channelId: Long,
        selfName: String,
        selfPhone: String,
        selfDescription: String = "",
        isAdmin: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val cleanPhone = selfPhone.trim().ifBlank { "LOCAL_SELF" }
        val normalized = normalizePhone(cleanPhone)
        val existing = channelMemberDao.getSelfMember(channelId)
        if (existing == null) {
            channelMemberDao.insertMember(
                ChannelMemberEntity(
                    channelId = channelId,
                    displayName = selfName.trim().ifBlank { "Operador 01" },
                    phoneNumber = selfPhone.trim(),
                    normalizedPhone = normalized,
                    isAdmin = isAdmin,
                    isSelf = true,
                    description = selfDescription.trim()
                )
            )
        } else {
            channelMemberDao.updateSelfMember(
                channelId = channelId,
                displayName = selfName.trim().ifBlank { "Operador 01" },
                phoneNumber = selfPhone.trim(),
                normalizedPhone = normalized,
                description = selfDescription.trim()
            )
        }
    }

    suspend fun createChannel(
        name: String,
        description: String,
        isPrivate: Boolean,
        pinCode: String?,
        contactPhone: String? = null,
        contactName: String? = null,
        selfName: String = "Operador 01",
        selfPhone: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val count = channelDao.countChannels() + 1
        val prefix = if (isPrivate) "PV" else "CH"
        val code = String.format(Locale.US, "%s-%02d", prefix, count)
        val freqValue = 446.006 + ((count - 1) * 0.0125)
        val freq = String.format(Locale.US, "%.3f", freqValue)
        val normalizedPhone = contactPhone?.takeIf { it.isNotBlank() }?.let(::normalizePhone)
        val now = System.currentTimeMillis()
        val id = channelDao.insertChannel(
            ChannelEntity(
                name = name.trim(),
                code = code,
                frequencyMhz = freq,
                description = description.trim(),
                isPrivate = isPrivate,
                pinCode = pinCode?.trim()?.takeIf { it.isNotEmpty() },
                contactPhone = normalizedPhone,
                contactName = contactName?.trim()?.takeIf { it.isNotEmpty() },
                iconKey = if (isPrivate) ChannelIconOption.LOCK.key else ChannelIconOption.PUBLIC.key,
                ownerIsAdmin = true,
                lastActivityAt = now,
                lastPreview = if (isPrivate) "Canal privado creado" else "Canal público listo"
            )
        )
        ensureSelfMember(id, selfName, selfPhone, "", isAdmin = true)
        if (!normalizedPhone.isNullOrBlank()) {
            channelMemberDao.insertMember(
                ChannelMemberEntity(
                    channelId = id,
                    displayName = contactName?.trim()?.ifBlank { contactPhone.trim() } ?: contactPhone.trim(),
                    phoneNumber = contactPhone.trim(),
                    normalizedPhone = normalizedPhone,
                    isAdmin = false,
                    isSelf = false
                )
            )
        }
        messageDao.insertMessage(
            MessageEntity(
                channelId = id,
                senderName = "Sistema FenixTalk",
                senderPhone = "LOCAL",
                isOutgoing = false,
                type = MessageType.SYSTEM.name,
                textContent = if (normalizedPhone != null) {
                    "Chat directo privado creado para $normalizedPhone."
                } else if (isPrivate) {
                    "Canal privado $code creado."
                } else {
                    "Canal público $code creado."
                },
                createdAt = now
            )
        )
        id
    }

    suspend fun updateChannelDetails(
        channelId: Long,
        name: String,
        description: String,
        iconKey: String
    ) = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return@withContext
        channelDao.updateChannelDetails(channelId, cleanName, description.trim(), iconKey)
    }

    suspend fun addMemberToChannel(
        channelId: Long,
        displayName: String,
        phoneNumber: String,
        description: String = "",
        isAdmin: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val cleanPhone = phoneNumber.trim()
        if (cleanPhone.isEmpty()) return@withContext
        val normalized = normalizePhone(cleanPhone)
        val cleanName = displayName.trim().ifBlank { cleanPhone }
        channelMemberDao.insertMember(
            ChannelMemberEntity(
                channelId = channelId,
                displayName = cleanName,
                phoneNumber = cleanPhone,
                normalizedPhone = normalized,
                isAdmin = isAdmin,
                isSelf = false,
                description = description.trim()
            )
        )
        // Do NOT auto-save channel members into global contacts; direct chats show phone-only until saved from the chat.
    }

    suspend fun setMemberAdminRole(memberId: Long, isAdmin: Boolean) = withContext(Dispatchers.IO) {
        channelMemberDao.updateMemberAdminRole(memberId, isAdmin)
    }

    suspend fun removeMemberFromChannel(memberId: Long) = withContext(Dispatchers.IO) {
        channelMemberDao.deleteMemberById(memberId)
    }

    suspend fun setSaveAudioEnabled(channelId: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        channelDao.updateSaveAudioEnabled(channelId, enabled)
    }

    suspend fun deleteChannel(channelId: Long) = withContext(Dispatchers.IO) {
        val paths = messageDao.getAttachmentPathsForChannel(channelId)
        paths.forEach { path ->
            runCatching { File(path).delete() }
        }
        channelDao.deleteChannelById(channelId)
    }

    suspend fun addContactAndOptionalChannel(
        displayName: String,
        rawPhone: String,
        alias: String
    ): Long = withContext(Dispatchers.IO) {
        val normalized = normalizePhone(rawPhone)
        val existing = contactDao.getByNormalizedPhone(normalized)
        if (existing != null) {
            return@withContext existing.id
        }
        contactDao.insertContact(
            ContactEntity(
                displayName = displayName.trim().ifEmpty { rawPhone.trim() },
                phoneNumber = rawPhone.trim(),
                normalizedPhone = normalized,
                alias = alias.trim()
            )
        )
    }

    suspend fun openOrCreateDirectChannel(
        contact: ContactEntity,
        selfName: String = "Operador 01",
        selfPhone: String = ""
    ): Long = withContext(Dispatchers.IO) {
        contact.linkedChannelId?.let { linkedId ->
            if (channelDao.getChannelById(linkedId) != null) return@withContext linkedId
        }
        val existing = channelDao.getDirectChannelByPhone(contact.normalizedPhone)
        if (existing != null) {
            contactDao.linkChannel(contact.id, existing.id)
            return@withContext existing.id
        }
        val newChannelId = createChannel(
            name = contact.displayName,
            description = "Línea directa privada con ${contact.phoneNumber}",
            isPrivate = true,
            pinCode = null,
            contactPhone = contact.phoneNumber,
            contactName = contact.displayName,
            selfName = selfName,
            selfPhone = selfPhone
        )
        contactDao.linkChannel(contact.id, newChannelId)
        newChannelId
    }

    suspend fun openOrCreateDirectChannelByPhone(
        displayName: String,
        rawPhone: String,
        selfName: String = "Operador 01",
        selfPhone: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val normalized = normalizePhone(rawPhone)
        val contact = contactDao.getByNormalizedPhone(normalized) ?: run {
            val id = contactDao.insertContact(
                ContactEntity(
                    displayName = displayName.trim().ifEmpty { rawPhone.trim() },
                    phoneNumber = rawPhone.trim(),
                    normalizedPhone = normalized
                )
            )
            ContactEntity(
                id = id,
                displayName = displayName.trim().ifEmpty { rawPhone.trim() },
                phoneNumber = rawPhone.trim(),
                normalizedPhone = normalized
            )
        }
        openOrCreateDirectChannel(contact, selfName, selfPhone)
    }

    suspend fun openOrCreateDirectChannelForMember(
        rawPhone: String,
        selfName: String = "Operador 01",
        selfPhone: String = "",
        selfDescription: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val cleanPhone = rawPhone.trim()
        val normalized = normalizePhone(cleanPhone)
        val savedContact = contactDao.getByNormalizedPhone(normalized)
        if (savedContact != null) {
            return@withContext openOrCreateDirectChannel(savedContact, selfName, selfPhone)
        }
        val existing = channelDao.getDirectChannelByPhone(normalized)
        if (existing != null) {
            ensureSelfMember(existing.id, selfName, selfPhone, selfDescription, isAdmin = true)
            return@withContext existing.id
        }
        // Create direct chat displaying ONLY the phone number until saved from inside the chat
        val newChannelId = createChannel(
            name = cleanPhone,
            description = "Línea directa privada con $cleanPhone",
            isPrivate = true,
            pinCode = null,
            contactPhone = cleanPhone,
            contactName = null,
            selfName = selfName,
            selfPhone = selfPhone
        )
        ensureSelfMember(newChannelId, selfName, selfPhone, selfDescription, isAdmin = true)
        newChannelId
    }

    suspend fun saveContactFromDirectChat(
        channelId: Long,
        rawPhone: String,
        displayName: String,
        alias: String
    ) = withContext(Dispatchers.IO) {
        val cleanPhone = rawPhone.trim()
        val normalized = normalizePhone(cleanPhone)
        val cleanName = displayName.trim().ifEmpty { cleanPhone }
        val existing = contactDao.getByNormalizedPhone(normalized)
        val contactId = if (existing != null) {
            contactDao.insertContact(
                existing.copy(
                    displayName = cleanName,
                    alias = alias.trim(),
                    linkedChannelId = channelId
                )
            )
        } else {
            contactDao.insertContact(
                ContactEntity(
                    displayName = cleanName,
                    phoneNumber = cleanPhone,
                    normalizedPhone = normalized,
                    alias = alias.trim(),
                    linkedChannelId = channelId
                )
            )
        }
        contactDao.linkChannel(contactId, channelId)
        val resolvedLabel = if (alias.trim().isNotEmpty()) "${cleanName} (${alias.trim()})" else cleanName
        channelDao.updateChannelNameAndContact(channelId, resolvedLabel, cleanName)
        channelMemberDao.updateOtherMemberNameByPhone(normalized, cleanName)
    }

    suspend fun deleteContact(contactId: Long) = withContext(Dispatchers.IO) {
        contactDao.deleteContactById(contactId)
    }

    suspend fun sendTextMessage(
        channelId: Long,
        senderName: String,
        senderPhone: String,
        text: String
    ) = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        messageDao.insertMessage(
            MessageEntity(
                channelId = channelId,
                senderName = senderName,
                senderPhone = senderPhone,
                isOutgoing = true,
                type = MessageType.TEXT.name,
                textContent = clean,
                createdAt = now
            )
        )
        channelDao.updateLastActivity(channelId, now, clean)
    }

    suspend fun sendToqueMessage(
        channelId: Long,
        senderName: String,
        senderPhone: String
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        messageDao.insertMessage(
            MessageEntity(
                channelId = channelId,
                senderName = senderName,
                senderPhone = senderPhone,
                isOutgoing = true,
                type = MessageType.TOQUE.name,
                textContent = "Te dio un toque",
                createdAt = now
            )
        )
        channelDao.updateLastActivity(channelId, now, "Diste un toque")
    }

    suspend fun sendVoiceMessage(
        channelId: Long,
        senderName: String,
        senderPhone: String,
        audioFilePath: String,
        durationMs: Long
    ) = withContext(Dispatchers.IO) {
        val file = File(audioFilePath)
        val now = System.currentTimeMillis()
        val secs = (durationMs / 1000L).coerceAtLeast(1L)
        messageDao.insertMessage(
            MessageEntity(
                channelId = channelId,
                senderName = senderName,
                senderPhone = senderPhone,
                isOutgoing = true,
                type = MessageType.VOICE.name,
                textContent = "Nota de voz",
                attachmentPath = file.absolutePath,
                attachmentName = file.name,
                attachmentMimeType = "audio/mp4",
                attachmentSizeBytes = if (file.exists()) file.length() else 0L,
                audioDurationMs = durationMs.coerceAtLeast(500L),
                createdAt = now
            )
        )
        channelDao.updateLastActivity(channelId, now, "Audio guardado (${formatDurationSeconds(secs)})")
    }

    suspend fun copyAndSendAttachment(
        channelId: Long,
        senderName: String,
        senderPhone: String,
        sourceUri: Uri,
        caption: String,
        forceImage: Boolean = false
    ): Result<CopiedAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var displayName = "archivo_${System.currentTimeMillis()}"
            var sizeBytes = 0L

            resolver.query(sourceUri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex >= 0) {
                        cursor.getString(nameIndex)?.takeIf { it.isNotBlank() }?.let {
                            displayName = it
                        }
                    }
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        sizeBytes = cursor.getLong(sizeIndex)
                    }
                }
            }

            val detectedMime = resolver.getType(sourceUri) ?: if (forceImage) "image/jpeg" else "application/octet-stream"
            val isImage = forceImage || detectedMime.startsWith("image/")
            val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val attachmentsDir = File(context.filesDir, "attachments").apply { mkdirs() }
            val destFile = File(attachmentsDir, "${System.currentTimeMillis()}_$safeName")

            resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("No se pudo leer el archivo seleccionado")

            val finalSize = if (destFile.length() > 0L) destFile.length() else sizeBytes
            val isVideo = detectedMime.startsWith("video/", ignoreCase = true)
            if (isVideo && finalSize > CloudflareConfig.MAX_VIDEO_BYTES) {
                runCatching { destFile.delete() }
                error("Los videos no pueden superar los 5 MB.")
            }
            val now = System.currentTimeMillis()
            val messageType = if (isImage) MessageType.IMAGE else MessageType.FILE
            val cleanCaption = caption.trim()
            messageDao.insertMessage(
                MessageEntity(
                    channelId = channelId,
                    senderName = senderName,
                    senderPhone = senderPhone,
                    isOutgoing = true,
                    type = messageType.name,
                    textContent = cleanCaption,
                    attachmentPath = destFile.absolutePath,
                    attachmentName = displayName,
                    attachmentMimeType = detectedMime,
                    attachmentSizeBytes = finalSize,
                    createdAt = now
                )
            )
            val preview = when {
                isImage && cleanCaption.isNotEmpty() -> "Foto: $cleanCaption"
                isImage -> "Foto adjunta"
                cleanCaption.isNotEmpty() -> "Archivo: $cleanCaption"
                else -> "Archivo: $displayName"
            }
            channelDao.updateLastActivity(channelId, now, preview)
            CopiedAttachment(
                absolutePath = destFile.absolutePath,
                displayName = displayName,
                mimeType = detectedMime,
                sizeBytes = finalSize,
                isImage = isImage
            )
        }
    }

    suspend fun insertIncomingMessage(
        channelId: Long,
        senderName: String,
        senderPhone: String,
        type: String,
        textContent: String,
        attachmentPath: String? = null,
        attachmentName: String? = null,
        attachmentMimeType: String? = null,
        attachmentSizeBytes: Long = 0L,
        audioDurationMs: Long = 0L,
        createdAt: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        messageDao.insertMessage(
            MessageEntity(
                channelId = channelId,
                senderName = senderName.ifBlank { senderPhone },
                senderPhone = senderPhone,
                isOutgoing = false,
                type = type,
                textContent = textContent,
                attachmentPath = attachmentPath,
                attachmentName = attachmentName,
                attachmentMimeType = attachmentMimeType,
                attachmentSizeBytes = attachmentSizeBytes,
                audioDurationMs = audioDurationMs,
                createdAt = createdAt
            )
        )
        val preview = when {
            type == MessageType.VOICE.name -> "Audio recibido"
            type == MessageType.IMAGE.name -> "Foto recibida"
            type == MessageType.FILE.name -> "Archivo: ${attachmentName ?: "adjunto"}"
            type == MessageType.TOQUE.name -> "Te dio un toque"
            else -> textContent
        }
        channelDao.updateLastActivity(channelId, createdAt, preview)
    }

    suspend fun editTextMessage(messageId: Long, newText: String): Boolean = withContext(Dispatchers.IO) {
        val clean = newText.trim()
        if (clean.isEmpty()) return@withContext false
        val msg = messageDao.getMessageById(messageId) ?: return@withContext false
        if (!canModifyMessage(msg)) return@withContext false
        messageDao.updateMessageText(messageId, clean)
        channelDao.updateLastActivity(msg.channelId, System.currentTimeMillis(), clean)
        true
    }

    suspend fun deleteMessage(messageId: Long): Boolean = withContext(Dispatchers.IO) {
        val msg = messageDao.getMessageById(messageId) ?: return@withContext false
        if (!canModifyMessage(msg)) return@withContext false
        msg.attachmentPath?.let { path ->
            runCatching { File(path).delete() }
        }
        messageDao.deleteMessageById(messageId)
        true
    }

    suspend fun saveProfileAvatarPhoto(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val dest = File(dir, "profile_avatar_${System.currentTimeMillis()}.jpg")
            // Clean previous avatar files
            dir.listFiles()?.forEach { runCatching { it.delete() } }
            resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: error("No se pudo leer la imagen seleccionada.")
            dest.absolutePath
        }
    }

    suspend fun clearProfileAvatarPhoto(currentPath: String) = withContext(Dispatchers.IO) {
        if (currentPath.isNotBlank()) {
            runCatching { File(currentPath).delete() }
        }
        runCatching {
            File(context.filesDir, "avatars").listFiles()?.forEach { it.delete() }
        }
    }

    suspend fun wipeAllDataAndReseed(database: AppDatabase) = withContext(Dispatchers.IO) {
        database.clearAllTables()
        runCatching {
            File(context.filesDir, "attachments").deleteRecursively()
            File(context.filesDir, "audio_notes").deleteRecursively()
            File(context.filesDir, "avatars").deleteRecursively()
        }
        ensureDefaultChannels()
    }

    companion object {
        const val MESSAGE_EDIT_WINDOW_MS = 3L * 60L * 1000L // 3 minutes

        fun canModifyMessage(message: MessageEntity, nowMs: Long = System.currentTimeMillis()): Boolean {
            if (!message.isOutgoing ||
                message.messageType == MessageType.SYSTEM ||
                message.messageType == MessageType.TOQUE
            ) return false
            return (nowMs - message.createdAt) <= MESSAGE_EDIT_WINDOW_MS
        }

        fun remainingModifySeconds(message: MessageEntity, nowMs: Long = System.currentTimeMillis()): Long {
            val remainingMs = MESSAGE_EDIT_WINDOW_MS - (nowMs - message.createdAt)
            return (remainingMs / 1000L).coerceAtLeast(0L)
        }

        fun normalizePhone(raw: String): String {
            val cleaned = raw.trim().replace(Regex("[^+0-9]"), "")
            return cleaned.ifEmpty { raw.trim() }
        }

        fun formatDurationSeconds(seconds: Long): String {
            val mins = seconds / 60
            val secs = seconds % 60
            return String.format(Locale.US, "%d:%02d", mins, secs)
        }

        fun formatFileSize(bytes: Long): String {
            return when {
                bytes < 1024 -> "$bytes B"
                bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
                else -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
            }
        }
    }
}
