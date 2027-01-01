package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

object DownloadStatus {
    const val AVAILABLE = "AVAILABLE"
    const val QUEUED = "QUEUED"
    const val DOWNLOADING = "DOWNLOADING"
    const val PAUSED = "PAUSED"
    const val COMPLETED = "COMPLETED"
    const val FAILED = "FAILED"
    const val CANCELLED = "CANCELLED"
}

object SyncStatus {
    const val PENDING = "PENDING"
    const val IN_PROGRESS = "IN_PROGRESS"
    const val SYNCED = "SYNCED"
    const val FAILED = "FAILED"
}

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val language: String,
    val description: String,
    val sourceEdition: String,
    val remoteUrl: String,
    val fileName: String,
    val localPath: String? = null,
    val isBundled: Boolean = false,
    val status: String = DownloadStatus.AVAILABLE,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val retryCount: Int = 0,
    val errorMessage: String? = null,
    val checksumSha256: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val status: String = SyncStatus.PENDING,
    val retryCount: Int = 0,
    val maxRetries: Int = 3,
    val lastError: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val isUser: Boolean,
    val text: String,
    val languageCode: String,
    val isAiGenerated: Boolean,
    val isOfflineFallback: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

data class NetworkStatus(
    val isOnline: Boolean = true,
    val isWifi: Boolean = false,
    val isMetered: Boolean = false,
    val transportLabel: String = "Connected",
)

data class StorageSummary(
    val downloadedBytes: Long = 0L,
    val tempBytes: Long = 0L,
    val completedCount: Int = 0,
    val inProgressCount: Int = 0,
    val freeDeviceBytes: Long = 0L,
)

data class VerifiedSurahCard(
    val number: Int,
    val name: String,
    val arabicName: String,
    val ayahCount: Int,
    val revelationType: String,
    val arabicText: String,
    val englishMeaning: String,
    val chichewaOverview: String,
    val sourceNote: String,
)

data class DuaDhikrItem(
    val id: String,
    val title: String,
    val occasion: String,
    val arabic: String,
    val transliteration: String,
    val englishMeaning: String,
    val chichewaNote: String,
    val sourceNote: String,
)

data class StarterPackSeed(
    val id: String,
    val title: String,
    val category: String,
    val language: String,
    val description: String,
    val sourceEdition: String,
    val fileName: String,
    val bundledTextContent: String,
    val isBundled: Boolean = true,
    val remoteUrl: String = "",
)
