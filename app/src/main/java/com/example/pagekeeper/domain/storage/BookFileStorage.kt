package com.example.pagekeeper.domain.storage

import java.io.InputStream

interface BookFileStorage {
    suspend fun getDisplayName(uriString: String): String?
    suspend fun copyToTempAndHash(uriString: String): TempFileWithHash
    fun openTempStream(tempFile: TempBookFile): InputStream
    suspend fun promoteTempBook(tempFile: TempBookFile, bookId: String): String
    suspend fun saveCover(bookId: String, bytes: ByteArray): String?
    suspend fun deleteTemp(tempFile: TempBookFile)
    suspend fun deleteBookFiles(filePath: String, coverPath: String?)
    fun getShareUri(filePath: String): String?
    fun resolveAbsolutePath(relativePath: String): String
}
