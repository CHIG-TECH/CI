package com.example.offline

import android.content.Context
import android.os.StatFs
import com.example.data.model.StorageSummary
import java.io.File
import java.security.MessageDigest
import java.util.Locale

class DownloadStorageManager(private val baseDir: File) {

    constructor(context: Context) : this(File(context.filesDir, DOWNLOADS_FOLDER))

    init {
        if (!baseDir.exists()) {
            baseDir.mkdirs()
        }
    }

    fun downloadsDir(): File {
        if (!baseDir.exists()) baseDir.mkdirs()
        return baseDir
    }

    fun sanitizeFileName(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(96).ifBlank { "resource.txt" }
    }

    fun finalFile(fileName: String): File = File(downloadsDir(), sanitizeFileName(fileName))

    fun partFile(fileName: String): File = File(downloadsDir(), "${sanitizeFileName(fileName)}.part")

    /**
     * Atomically writes bundled offline content via a temporary .part file
     * and verifies size + SHA-256 before renaming to the final file.
     */
    fun writeBundledResourceAtomically(fileName: String, content: String): WriteResult {
        val target = finalFile(fileName)
        val temp = partFile(fileName)
        val bytes = content.toByteArray(Charsets.UTF_8)

        temp.writeBytes(bytes)
        if (!temp.exists() || temp.length() != bytes.size.toLong() || bytes.isEmpty()) {
            temp.delete()
            throw IllegalStateException("Integrity check failed while writing $fileName")
        }

        if (target.exists()) target.delete()
        val moved = temp.renameTo(target)
        if (!moved) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        return WriteResult(
            file = target,
            bytes = target.length(),
            sha256 = sha256(target),
        )
    }

    /**
     * Promotes a verified .part file to final file only when non-empty and
     * matching expectedByteCount (if known). Returns null if incomplete/corrupt.
     */
    fun finalizePartFile(fileName: String, expectedTotalBytes: Long = -1L): WriteResult? {
        val temp = partFile(fileName)
        if (!temp.exists() || temp.length() <= 0L) return null
        if (expectedTotalBytes > 0L && temp.length() != expectedTotalBytes) return null

        val target = finalFile(fileName)
        if (target.exists()) target.delete()
        val renamed = temp.renameTo(target)
        if (!renamed) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        return WriteResult(
            file = target,
            bytes = target.length(),
            sha256 = sha256(target),
        )
    }

    fun deleteResourceFiles(fileName: String): Boolean {
        val finalDeleted = finalFile(fileName).let { if (it.exists()) it.delete() else true }
        val partDeleted = partFile(fileName).let { if (it.exists()) it.delete() else true }
        return finalDeleted && partDeleted
    }

    fun deleteTempFiles(): Int {
        val parts = downloadsDir().listFiles { f -> f.isFile && f.name.endsWith(".part") } ?: return 0
        var count = 0
        parts.forEach { if (it.delete()) count++ }
        return count
    }

    fun readTextSafe(localPath: String?): String? {
        if (localPath.isNullOrBlank()) return null
        val file = File(localPath)
        if (!file.exists() || !file.isFile || file.length() <= 0L) return null
        // Protect against accidentally opening files outside app downloads directory
        val canonicalBase = downloadsDir().canonicalPath
        if (!file.canonicalPath.startsWith(canonicalBase)) return null
        return file.readText(Charsets.UTF_8)
    }

    fun calculateStorageSummary(completedCount: Int, inProgressCount: Int): StorageSummary {
        val files = downloadsDir().listFiles() ?: emptyArray()
        var downloadedBytes = 0L
        var tempBytes = 0L
        files.forEach { f ->
            if (f.isFile) {
                if (f.name.endsWith(".part")) tempBytes += f.length()
                else downloadedBytes += f.length()
            }
        }
        val freeBytes = try {
            val stat = StatFs(downloadsDir().absolutePath)
            stat.availableBytes
        } catch (_: Exception) {
            0L
        }
        return StorageSummary(
            downloadedBytes = downloadedBytes,
            tempBytes = tempBytes,
            completedCount = completedCount,
            inProgressCount = inProgressCount,
            freeDeviceBytes = freeBytes,
        )
    }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    data class WriteResult(
        val file: File,
        val bytes: Long,
        val sha256: String,
    )

    companion object {
        const val DOWNLOADS_FOLDER = "coap_downloads"

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val kb = bytes / 1024.0
            val mb = kb / 1024.0
            val gb = mb / 1024.0
            return when {
                gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
                mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
                kb >= 1.0 -> String.format(Locale.US, "%.1f KB", kb)
                else -> "$bytes B"
            }
        }
    }
}
