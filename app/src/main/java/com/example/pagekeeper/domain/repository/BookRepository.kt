package com.example.pagekeeper.domain.repository

import com.example.pagekeeper.domain.model.Book
import com.example.pagekeeper.domain.model.BookFilter
import kotlinx.coroutines.flow.Flow

interface BookRepository {
    fun observeBooks(filter: BookFilter): Flow<List<Book>>
    suspend fun existsByContentHash(contentHash: String): Boolean
    suspend fun insertBook(book: Book, contentHash: String)
    suspend fun toggleFavorite(bookId: String)
    suspend fun toggleFinished(bookId: String)
    suspend fun markFavorites(bookIds: Set<String>)
    suspend fun deleteBooks(bookIds: Set<String>)
    suspend fun getShareUris(bookIds: List<String>): List<String>
}
