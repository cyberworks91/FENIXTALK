package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels ORDER BY lastActivityAt DESC")
    fun observeAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelById(channelId: Long): ChannelEntity?

    @Query("SELECT * FROM channels WHERE contactPhone = :normalizedPhone AND isPrivate = 1 LIMIT 1")
    suspend fun getDirectChannelByPhone(normalizedPhone: String): ChannelEntity?

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun countChannels(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: ChannelEntity): Long

    @Update
    suspend fun updateChannel(channel: ChannelEntity)

    @Query("UPDATE channels SET name = :name, description = :description, iconKey = :iconKey WHERE id = :channelId")
    suspend fun updateChannelDetails(channelId: Long, name: String, description: String, iconKey: String)

    @Query("UPDATE channels SET name = :name, contactName = :contactName WHERE id = :channelId")
    suspend fun updateChannelNameAndContact(channelId: Long, name: String, contactName: String)

    @Query("UPDATE channels SET lastActivityAt = :timestamp, lastPreview = :preview WHERE id = :channelId")
    suspend fun updateLastActivity(channelId: Long, timestamp: Long, preview: String)

    @Query("UPDATE channels SET saveAudioEnabled = :enabled WHERE id = :channelId")
    suspend fun updateSaveAudioEnabled(channelId: Long, enabled: Boolean)

    @Query("DELETE FROM channels WHERE id = :channelId")
    suspend fun deleteChannelById(channelId: Long)
}

@Dao
interface ChannelMemberDao {
    @Query("SELECT * FROM channel_members WHERE channelId = :channelId ORDER BY isSelf DESC, displayName COLLATE NOCASE ASC")
    fun observeMembersForChannel(channelId: Long): Flow<List<ChannelMemberEntity>>

    @Query("SELECT * FROM channel_members WHERE channelId = :channelId AND isSelf = 1 LIMIT 1")
    suspend fun getSelfMember(channelId: Long): ChannelMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: ChannelMemberEntity): Long

    @Query("UPDATE channel_members SET displayName = :displayName, phoneNumber = :phoneNumber, normalizedPhone = :normalizedPhone, description = :description WHERE channelId = :channelId AND isSelf = 1")
    suspend fun updateSelfMember(channelId: Long, displayName: String, phoneNumber: String, normalizedPhone: String, description: String)

    @Query("UPDATE channel_members SET displayName = :displayName WHERE normalizedPhone = :normalizedPhone AND isSelf = 0")
    suspend fun updateOtherMemberNameByPhone(normalizedPhone: String, displayName: String)

    @Query("UPDATE channel_members SET isAdmin = :isAdmin WHERE id = :memberId")
    suspend fun updateMemberAdminRole(memberId: Long, isAdmin: Boolean)

    @Query("DELETE FROM channel_members WHERE id = :memberId")
    suspend fun deleteMemberById(memberId: Long)
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY displayName COLLATE NOCASE ASC")
    fun observeAllContacts(): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE normalizedPhone = :normalizedPhone LIMIT 1")
    suspend fun getByNormalizedPhone(normalizedPhone: String): ContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: ContactEntity): Long

    @Query("UPDATE contacts SET linkedChannelId = :channelId WHERE id = :contactId")
    suspend fun linkChannel(contactId: Long, channelId: Long)

    @Query("DELETE FROM contacts WHERE id = :contactId")
    suspend fun deleteContactById(contactId: Long)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE channelId = :channelId ORDER BY createdAt ASC")
    fun observeMessagesForChannel(channelId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE channelId = :channelId ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecentMessages(channelId: Long, limit: Int): Flow<List<MessageEntity>>

    @Query("SELECT COUNT(*) FROM messages WHERE channelId = :channelId")
    fun observeMessageCount(channelId: Long): Flow<Int>

    @Query("SELECT * FROM messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: Long): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("UPDATE messages SET textContent = :newText, isEdited = 1 WHERE id = :messageId")
    suspend fun updateMessageText(messageId: Long, newText: String)

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: Long)

    @Query("SELECT attachmentPath FROM messages WHERE channelId = :channelId AND attachmentPath IS NOT NULL")
    suspend fun getAttachmentPathsForChannel(channelId: Long): List<String>
}
