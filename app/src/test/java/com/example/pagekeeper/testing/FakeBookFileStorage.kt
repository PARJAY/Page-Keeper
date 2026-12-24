package com.example.pagekeeper.testing

import com.example.pagekeeper.domain.storage.BookFileStorage
import com.example.pagekeeper.domain.storage.TempBookFile
import com.example.pagekeeper.domain.storage.TempFileWithHash
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

class FakeBookFileStorage : BookFileStorage {

    data class SourceEntry(
        val displayName: String?,
        val bytes: ByteArray,
    )

    private val sources = mutableMapOf<String, SourceEntry>()
    val tempFiles = mutableMapOf<String, ByteArray>()
    val storedFiles = mutableMapOf<String, ByteArray>()
    var copyFailure: Exception? = null
    var rejectCoverBytes: Boolean = false
    private var tempCounter = 0

    fun registerSource(uriString: String, displayName: String?, bytes: ByteArray) {
        sources[uriString] = SourceEntry(displayName, bytes)
    }

    override suspend fun getDisplayName(uriString: String): String? =
        sources[uriString]?.displayName

    override suspend fun copyToTempAndHash(uriString: String): TempFileWithHash {
        copyFailure?.let { throw it }
        val entry = sources[uriString] ?: throw IOException("Missing source for $uriString")
        val tempPath = "tmp/temp_${++tempCounter}.fb2.tmp"
        tempFiles[tempPath] = entry.bytes.copyOf()
        val digest = MessageDigest.getInstance("SHA-256").digest(entry.bytes)
        val hashHex = digest.joinToString("") { "%02x".format(it) }
        return TempFileWithHash(TempBookFile(tempPath), hashHex)
    }

    override fun openTempStream(tempFile: TempBookFile): InputStream {
        val bytes = tempFiles[tempFile.path] ?: throw IOException("Missing temp file ${tempFile.path}")
        return ByteArrayInputStream(bytes)
    }

    override suspend fun promoteTempBook(tempFile: TempBookFile, bookId: String): String {
        val bytes = tempFiles.remove(tempFile.path)
            ?: throw IOException("Missing temp file ${tempFile.path}")
        val relativePath = "books/$bookId.fb2"
        storedFiles[relativePath] = bytes
        return relativePath
    }

    override suspend fun saveCover(bookId: String, bytes: ByteArray): String? {
        if (rejectCoverBytes || bytes.isEmpty()) return null
        val relativePath = "covers/$bookId.img"
        storedFiles[relativePath] = bytes.copyOf()
        return relativePath
    }

    override suspend fun deleteTemp(tempFile: TempBookFile) {
        tempFiles.remove(tempFile.path)
    }

    override suspend fun deleteBookFiles(filePath: String, coverPath: String?) {
        if (filePath.isNotEmpty()) storedFiles.remove(filePath)
        if (coverPath != null) storedFiles.remove(coverPath)
    }

    override fun getShareUri(filePath: String): String? {
        if (filePath !in storedFiles) return null
        return "content://com.example.pagekeeper.fileprovider/$filePath"
    }

    override fun resolveAbsolutePath(relativePath: String): String =
        "/fake/files/$relativePath"
}
