package com.example.pagekeeper.testing

import com.example.pagekeeper.domain.model.Book
import com.example.pagekeeper.domain.model.BookFilter
import com.example.pagekeeper.domain.repository.BookRepository
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.map

class FakeBookRepository(
    initialBooks: List<Book>? = emptyList(),
) : BookRepository {

    private data class StoredBook(
        val book: Book,
        val contentHash: String,
    )

    private val entries = MutableSharedFlow<List<StoredBook>>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private var latestEntries: List<StoredBook> = emptyList()

    var missingShareBookIds: Set<String> = emptySet()

    init {
        if (initialBooks != null) {
            emitBooks(initialBooks)
        }
    }

    fun emitBooks(books: List<Book>) {
        latestEntries = books.map { book -> StoredBook(book, contentHash = "hash-${book.id}") }
        entries.tryEmit(latestEntries)
    }

    val currentBooks: List<Book>
        get() = latestEntries.map { it.book }

    override fun observeBooks(filter: BookFilter): Flow<List<Book>> =
        entries.map { list ->
            list.map { it.book }
                .filter { book ->
                    when (filter) {
                        BookFilter.ALL -> true
                        BookFilter.FAVORITES -> book.isFavorite
                        BookFilter.FINISHED -> book.isFinished
                    }
                }
                .sortedByDescending { it.dateAdded }
        }

    override suspend fun existsByContentHash(contentHash: String): Boolean =
        latestEntries.any { it.contentHash == contentHash }

    override suspend fun insertBook(book: Book, contentHash: String) {
        if (latestEntries.any { it.contentHash == contentHash }) {
            throw IllegalStateException("Duplicate contentHash")
        }
        latestEntries = latestEntries + StoredBook(book, contentHash)
        entries.tryEmit(latestEntries)
    }

    override suspend fun toggleFavorite(bookId: String) {
        latestEntries = latestEntries.map { entry ->
            if (entry.book.id == bookId) {
                entry.copy(book = entry.book.copy(isFavorite = !entry.book.isFavorite))
            } else {
                entry
            }
        }
        entries.tryEmit(latestEntries)
    }

    override suspend fun toggleFinished(bookId: String) {
        latestEntries = latestEntries.map { entry ->
            if (entry.book.id == bookId) {
                entry.copy(book = entry.book.copy(isFinished = !entry.book.isFinished))
            } else {
                entry
            }
        }
        entries.tryEmit(latestEntries)
    }

    override suspend fun markFavorites(bookIds: Set<String>) {
        latestEntries = latestEntries.map { entry ->
            if (entry.book.id in bookIds) {
                entry.copy(book = entry.book.copy(isFavorite = true))
            } else {
                entry
            }
        }
        entries.tryEmit(latestEntries)
    }

    override suspend fun deleteBooks(bookIds: Set<String>) {
        latestEntries = latestEntries.filterNot { it.book.id in bookIds }
        entries.tryEmit(latestEntries)
    }

    override suspend fun getShareUris(bookIds: List<String>): List<String> {
        val booksById = latestEntries.associate { it.book.id to it.book }
        return bookIds.mapNotNull { id ->
            if (id in missingShareBookIds) return@mapNotNull null
            val book = booksById[id] ?: return@mapNotNull null
            "content://com.example.pagekeeper.fileprovider/${book.filePath}"
        }
    }
}
