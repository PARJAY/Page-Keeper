package com.example.pagekeeper.data.storage

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.pagekeeper.di.IoDispatcher
import com.example.pagekeeper.domain.storage.BookFileStorage
import com.example.pagekeeper.domain.storage.TempBookFile
import com.example.pagekeeper.domain.storage.TempFileWithHash
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import androidx.core.net.toUri

class AndroidBookFileStorage @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : BookFileStorage {

    private val fileProviderAuthority: String = "${context.packageName}.fileprovider"

    override suspend fun getDisplayName(uriString: String): String? = withContext(ioDispatcher) {
        val uri = uriString.toUri()
        val queriedName = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    cursor.getString(nameIndex)
                } else {
                    null
                }
            }
        }.getOrNull()

        queriedName?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    override suspend fun copyToTempAndHash(uriString: String): TempFileWithHash =
        withContext(ioDispatcher) {
            val uri = uriString.toUri()
            val tempDir = File(context.filesDir, DIR_TMP).apply { mkdirs() }
            val tempFile = File(tempDir, "${UUID.randomUUID()}.fb2.tmp")

            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: throw IOException("Unable to open selected file stream")
                val digest = MessageDigest.getInstance("SHA-256")

                DigestInputStream(inputStream, digest).use { digestIn ->
                    tempFile.outputStream().use { out ->
                        digestIn.copyTo(out)
                    }
                }

                val hashHex = digest.digest().joinToString(separator = "") { byte ->
                    "%02x".format(byte)
                }
                TempFileWithHash(
                    tempFile = TempBookFile(tempFile.absolutePath),
                    contentHash = hashHex,
                )
            } catch (e: Exception) {
                tempFile.delete()
                throw e
            }
        }

    override fun openTempStream(tempFile: TempBookFile): InputStream =
        FileInputStream(File(tempFile.path))

    override suspend fun promoteTempBook(tempFile: TempBookFile, bookId: String): String =
        withContext(ioDispatcher) {
            val source = File(tempFile.path)
            val booksDir = File(context.filesDir, DIR_BOOKS).apply { mkdirs() }
            val relativePath = "$DIR_BOOKS/$bookId.fb2"
            val destination = File(booksDir, "$bookId.fb2")

            if (!source.renameTo(destination)) {
                source.inputStream().use { input ->
                    destination.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                source.delete()
            }
            relativePath
        }

    override suspend fun saveCover(bookId: String, bytes: ByteArray): String? =
        withContext(ioDispatcher) {
            if (!isDecodableImage(bytes)) return@withContext null

            val coversDir = File(context.filesDir, DIR_COVERS).apply { mkdirs() }
            val relativePath = "$DIR_COVERS/$bookId.img"
            val destination = File(coversDir, "$bookId.img")
            destination.writeBytes(bytes)
            relativePath
        }

    override suspend fun deleteTemp(tempFile: TempBookFile) {
        withContext(ioDispatcher) {
            File(tempFile.path).delete()
        }
    }

    override suspend fun deleteBookFiles(filePath: String, coverPath: String?) {
        withContext(ioDispatcher) {
            if (filePath.isNotEmpty()) {
                File(context.filesDir, filePath).delete()
            }
            if (coverPath != null) {
                File(context.filesDir, coverPath).delete()
            }
        }
    }

    override fun getShareUri(filePath: String): String? {
        val file = File(context.filesDir, filePath)
        if (!file.exists()) return null
        return FileProvider.getUriForFile(context, fileProviderAuthority, file).toString()
    }

    override fun resolveAbsolutePath(relativePath: String): String =
        File(context.filesDir, relativePath).absolutePath

    private fun isDecodableImage(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        return options.outWidth > 0 && options.outHeight > 0
    }

    private companion object {
        const val DIR_TMP = "tmp"
        const val DIR_BOOKS = "books"
        const val DIR_COVERS = "covers"
    }
}
