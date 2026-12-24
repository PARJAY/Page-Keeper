package com.example.pagekeeper.domain.usecase

import com.example.pagekeeper.di.IoDispatcher
import com.example.pagekeeper.domain.fb2.Fb2MetadataParser
import com.example.pagekeeper.domain.fb2.Fb2ParseResult
import com.example.pagekeeper.domain.model.Book
import com.example.pagekeeper.domain.model.ImportResult
import com.example.pagekeeper.domain.repository.BookRepository
import com.example.pagekeeper.domain.storage.BookFileStorage
import com.example.pagekeeper.domain.storage.TempBookFile
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class ImportBookUseCase internal constructor(
    private val fileStorage: BookFileStorage,
    private val metadataParser: Fb2MetadataParser,
    private val bookRepository: BookRepository,
    private val ioDispatcher: CoroutineDispatcher,
    private val idGenerator: () -> String,
    private val clock: () -> Long,
) {
    @Inject
    constructor(
        fileStorage: BookFileStorage,
        metadataParser: Fb2MetadataParser,
        bookRepository: BookRepository,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ) : this(
        fileStorage = fileStorage,
        metadataParser = metadataParser,
        bookRepository = bookRepository,
        ioDispatcher = ioDispatcher,
        idGenerator = { UUID.randomUUID().toString() },
        clock = { System.currentTimeMillis() },
    )

    suspend operator fun invoke(uriString: String): ImportResult = withContext(ioDispatcher) {
        val displayName = fileStorage.getDisplayName(uriString)
        if (displayName == null || !displayName.endsWith(FB2_EXTENSION, ignoreCase = true)) {
            return@withContext ImportResult.UnsupportedFormat
        }

        val tempWithHash = try {
            fileStorage.copyToTempAndHash(uriString)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext ImportResult.StorageError(e.message ?: "Failed to read selected file")
        }

        if (bookRepository.existsByContentHash(tempWithHash.contentHash)) {
            fileStorage.deleteTemp(tempWithHash.tempFile)
            return@withContext ImportResult.DuplicateBook
        }

        val parseResult = try {
            fileStorage.openTempStream(tempWithHash.tempFile).use { stream ->
                metadataParser.parse(stream)
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) { fileStorage.deleteTemp(tempWithHash.tempFile) }
            throw e
        } catch (e: Exception) {
            fileStorage.deleteTemp(tempWithHash.tempFile)
            return@withContext ImportResult.ParseError(e.message ?: "Failed to parse FB2 metadata")
        }

        val metadata = when (parseResult) {
            is Fb2ParseResult.MalformedXml -> {
                fileStorage.deleteTemp(tempWithHash.tempFile)
                return@withContext ImportResult.ParseError(parseResult.reason)
            }

            is Fb2ParseResult.Success -> parseResult.metadata
        }

        val bookId = idGenerator()
        var promotedFilePath: String? = null
        var savedCoverPath: String? = null

        try {
            promotedFilePath = fileStorage.promoteTempBook(tempWithHash.tempFile, bookId)
            savedCoverPath = metadata.coverBytes?.let { bytes ->
                fileStorage.saveCover(bookId, bytes)
            }

            val fallbackTitle = stripFb2Extension(displayName).ifBlank { DEFAULT_TITLE }
            val book = Book(
                id = bookId,
                title = metadata.title?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                author = metadata.author?.takeIf { it.isNotBlank() } ?: DEFAULT_AUTHOR,
                filePath = promotedFilePath,
                coverPath = savedCoverPath,
                dateAdded = clock(),
                isFavorite = false,
                isFinished = false,
            )
            bookRepository.insertBook(book, tempWithHash.contentHash)
            ImportResult.Success(bookId)
        } catch (e: CancellationException) {
            cleanupFailedImport(tempWithHash.tempFile, promotedFilePath, savedCoverPath)
            throw e
        } catch (e: Exception) {
            cleanupFailedImport(tempWithHash.tempFile, promotedFilePath, savedCoverPath)
            if (bookRepository.existsByContentHash(tempWithHash.contentHash)) {
                ImportResult.DuplicateBook
            } else {
                ImportResult.StorageError(e.message ?: "Failed to save imported book")
            }
        }
    }

    private suspend fun cleanupFailedImport(
        tempFile: TempBookFile,
        promotedFilePath: String?,
        savedCoverPath: String?,
    ) = withContext(NonCancellable) {
        fileStorage.deleteTemp(tempFile)
        if (promotedFilePath != null) {
            fileStorage.deleteBookFiles(promotedFilePath, savedCoverPath)
        } else if (savedCoverPath != null) {
            fileStorage.deleteBookFiles("", savedCoverPath)
        }
    }

    private fun stripFb2Extension(fileName: String): String =
        if (fileName.length > FB2_EXTENSION.length &&
            fileName.endsWith(FB2_EXTENSION, ignoreCase = true)
        ) {
            fileName.dropLast(FB2_EXTENSION.length).trim()
        } else {
            fileName.trim()
        }

    private companion object {
        const val FB2_EXTENSION = ".fb2"
        const val DEFAULT_TITLE = "Untitled"
        const val DEFAULT_AUTHOR = "Unknown Author"
    }
}
